package com.example.data.system

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.OverlayHudStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * User-initiated foreground service that renders a lightweight, draggable
 * FPS On Display floating HUD pill EVERYWHERE on the display (over Home Screen,
 * other apps, and fullscreen games).
 * Displays real Choreographer display/vsync FPS, refresh rate (Hz), RAM %, and battery temp (°C).
 */
class FpsOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var fpsTextView: TextView? = null
    private var detailTextView: TextView? = null
    private var dotView: View? = null
    private var fpsMonitor: FpsMonitor? = null
    private var telemetryProvider: DeviceTelemetryProvider? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentStyle: OverlayHudStyle = OverlayHudStyle.STANDARD
    private var currentOpacity: Float = 0.9f
    private var currentScale: Float = 1.0f
    private var showTemp: Boolean = true
    private var showRam: Boolean = true
    private var latestFps: Float = 0f
    private var latestFrameMs: Float = 0f
    private var latestHz: Float = 60f
    private var latestRamPct: Int = 0
    private var latestTempC: Float = 0f
    private var stoppedByUser: Boolean = false

    private val prefs by lazy {
        getSharedPreferences(OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val telemetryRunnable = object : Runnable {
        override fun run() {
            val snap = telemetryProvider?.snapshot()
            if (snap != null) {
                latestHz = snap.currentRefreshRateHz.coerceAtLeast(30f)
                latestRamPct = snap.ramUsagePercent
                latestTempC = snap.batteryTempCelsius
                updateOverlayTexts()
            }
            mainHandler.postDelayed(this, 1800L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        telemetryProvider = DeviceTelemetryProvider(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        createNotificationChannel()
        startForegroundWithType()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stoppedByUser = true
                markUserStopped()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_STYLE -> {
                readExtras(intent)
                persistStylePrefs()
                applyOverlayAppearance()
                updateOverlayTexts()
                return START_STICKY
            }
            else -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                stoppedByUser = false
                if (intent != null) {
                    readExtras(intent)
                    persistStylePrefs()
                } else {
                    // System restarted sticky service after memory pressure — restore saved config
                    loadPersistedStylePrefs()
                }
                if (overlayView == null) {
                    showOverlayWindow()
                } else {
                    applyOverlayAppearance()
                }
                startMonitors()
                return START_STICKY
            }
        }
    }

    private fun readExtras(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(EXTRA_STYLE)?.let { currentStyle = OverlayHudStyle.fromId(it) }
        if (intent.hasExtra(EXTRA_OPACITY)) {
            currentOpacity = intent.getFloatExtra(EXTRA_OPACITY, 0.9f).coerceIn(0.45f, 1f)
        }
        if (intent.hasExtra(EXTRA_SCALE)) {
            currentScale = intent.getFloatExtra(EXTRA_SCALE, 1f).coerceIn(0.85f, 1.25f)
        }
        if (intent.hasExtra(EXTRA_SHOW_TEMP)) {
            showTemp = intent.getBooleanExtra(EXTRA_SHOW_TEMP, true)
        }
        if (intent.hasExtra(EXTRA_SHOW_RAM)) {
            showRam = intent.getBooleanExtra(EXTRA_SHOW_RAM, true)
        }
    }

    private fun persistStylePrefs() {
        prefs.edit()
            .putString(KEY_STYLE, currentStyle.id)
            .putFloat(KEY_OPACITY, currentOpacity)
            .putFloat(KEY_SCALE, currentScale)
            .putBoolean(KEY_SHOW_TEMP, showTemp)
            .putBoolean(KEY_SHOW_RAM, showRam)
            .putBoolean(KEY_DESIRED, true)
            .apply()
    }

    private fun loadPersistedStylePrefs() {
        currentStyle = OverlayHudStyle.fromId(prefs.getString(KEY_STYLE, OverlayHudStyle.STANDARD.id) ?: OverlayHudStyle.STANDARD.id)
        currentOpacity = prefs.getFloat(KEY_OPACITY, 0.9f).coerceIn(0.45f, 1f)
        currentScale = prefs.getFloat(KEY_SCALE, 1.0f).coerceIn(0.85f, 1.25f)
        showTemp = prefs.getBoolean(KEY_SHOW_TEMP, true)
        showRam = prefs.getBoolean(KEY_SHOW_RAM, true)
    }

    private fun markUserStopped() {
        prefs.edit().putBoolean(KEY_DESIRED, false).apply()
        _userClosedEvent.value = System.currentTimeMillis()
    }

    private fun startForegroundWithType() {
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            // Gracefully avoid crash if OS temporarily restricts foreground promotion
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FPS On Display Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the floating FPS HUD visible everywhere outside the app."
                setShowBadge(false)
            }
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FpsOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("PulseFPS • On Display")
            .setContentText("Showing live FPS everywhere • Tap Stop to hide")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlayWindow() {
        val wm = windowManager ?: return
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val hPad = dp(10)
            val vPad = dp(6)
            setPadding(hPad, vPad, hPad, vPad)
            elevation = dp(10).toFloat()
        }

        val dot = View(this).apply {
            val dotSize = dp(7)
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00E676"))
            }
        }

        val fpsTv = TextView(this).apply {
            setTextColor(Color.parseColor("#00E676"))
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            text = "— FPS"
        }

        val detailTv = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(7)
            }
        }

        val closeTv = TextView(this).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            text = "×"
            setPadding(dp(10), dp(2), dp(4), dp(2))
            setOnClickListener {
                stoppedByUser = true
                markUserStopped()
                stopSelf()
            }
        }

        container.addView(dot)
        container.addView(fpsTv)
        container.addView(detailTv)
        container.addView(closeTv)

        overlayView = container
        dotView = dot
        fpsTextView = fpsTv
        detailTextView = detailTv

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val savedX = prefs.getInt(KEY_POS_X, dp(14))
        val savedY = prefs.getInt(KEY_POS_Y, dp(68))

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX.coerceAtLeast(0)
            y = savedY.coerceAtLeast(0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        // Smooth drag anywhere across Home screen, apps & fullscreen games + tap to cycle style
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            val metrics = resources.displayMetrics
            val maxX = (metrics.widthPixels - container.width).coerceAtLeast(0)
            val maxY = (metrics.heightPixels - container.height).coerceAtLeast(0)

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    params.x = (initialX + dx).coerceIn(0, maxX)
                    params.y = (initialY + dy).coerceIn(0, maxY)
                    try {
                        wm.updateViewLayout(container, params)
                    } catch (_: Exception) {
                        // Safe ignore if detached
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        // Quick tap cycles Compact -> FPS+Hz -> Pro HUD
                        val nextIdx = (currentStyle.ordinal + 1) % OverlayHudStyle.entries.size
                        currentStyle = OverlayHudStyle.entries[nextIdx]
                        persistStylePrefs()
                        updateOverlayTexts()
                    } else {
                        prefs.edit()
                            .putInt(KEY_POS_X, params.x)
                            .putInt(KEY_POS_Y, params.y)
                            .apply()
                    }
                    true
                }
                else -> false
            }
        }

        applyOverlayAppearance()

        try {
            wm.addView(container, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun applyOverlayAppearance() {
        val view = overlayView ?: return
        val bgAlpha = (currentOpacity * 240).roundToInt().coerceIn(90, 248)
        view.background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.argb(bgAlpha, 9, 12, 16))
            setStroke(dp(1), Color.argb(200, 0, 230, 118))
        }
        fpsTextView?.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * currentScale)
        detailTextView?.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * currentScale)
    }

    private fun startMonitors() {
        telemetryProvider?.snapshot()?.let {
            latestHz = it.currentRefreshRateHz.coerceAtLeast(30f)
            latestRamPct = it.ramUsagePercent
            latestTempC = it.batteryTempCelsius
        }
        mainHandler.removeCallbacks(telemetryRunnable)
        mainHandler.post(telemetryRunnable)

        if (fpsMonitor == null) {
            fpsMonitor = FpsMonitor(
                targetHzProvider = { latestHz },
                onSnapshot = { snap ->
                    latestFps = snap.currentFps
                    latestFrameMs = snap.frameTimeMs
                    updateOverlayTexts()
                }
            )
            fpsMonitor?.start()
        }
    }

    private fun updateOverlayTexts() {
        val fpsTv = fpsTextView ?: return
        val detailTv = detailTextView ?: return
        val fpsInt = latestFps.roundToInt().coerceAtLeast(0)
        val fpsColor = when {
            latestFps <= 0f -> Color.parseColor("#00D4FF")
            latestFps >= latestHz * 0.85f -> Color.parseColor("#00E676")
            latestFps >= latestHz * 0.6f -> Color.parseColor("#FFB300")
            else -> Color.parseColor("#FF3B5C")
        }
        fpsTv.setTextColor(fpsColor)
        (dotView?.background as? GradientDrawable)?.setColor(fpsColor)
        fpsTv.text = if (fpsInt > 0) "$fpsInt FPS" else "${latestHz.roundToInt()} Hz"

        val extras = mutableListOf<String>()
        when (currentStyle) {
            OverlayHudStyle.COMPACT -> {
                detailTv.visibility = View.GONE
                return
            }
            OverlayHudStyle.STANDARD -> {
                if (latestFrameMs > 0f) extras.add("${"%.0f".format(latestFrameMs)}ms")
                extras.add("${latestHz.roundToInt()}Hz")
            }
            OverlayHudStyle.PRO -> {
                extras.add("${latestHz.roundToInt()}Hz")
                if (showRam) extras.add("RAM ${latestRamPct}%")
                if (showTemp && latestTempC > 0f) extras.add("${"%.0f".format(latestTempC)}°C")
            }
        }
        detailTv.visibility = if (extras.isEmpty()) View.GONE else View.VISIBLE
        detailTv.text = extras.joinToString(" • ")
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep floating FPS HUD alive even when the user swipes PulseFPS out of Recents
        if (!stoppedByUser && prefs.getBoolean(KEY_DESIRED, false) && Settings.canDrawOverlays(this)) {
            startMonitors()
        } else {
            super.onTaskRemoved(rootIntent)
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).roundToInt()
    }

    override fun onDestroy() {
        _isRunning.value = false
        mainHandler.removeCallbacks(telemetryRunnable)
        fpsMonitor?.stop()
        fpsMonitor = null
        overlayView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
                // Safe ignore
            }
        }
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "pulse_fps_overlay_channel"
        private const val NOTIFICATION_ID = 4201
        private const val OVERLAY_PREFS_NAME = "pulse_fps_overlay_state"

        private const val KEY_STYLE = "style"
        private const val KEY_OPACITY = "opacity"
        private const val KEY_SCALE = "scale"
        private const val KEY_SHOW_TEMP = "show_temp"
        private const val KEY_SHOW_RAM = "show_ram"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_DESIRED = "desired"

        const val ACTION_START = "com.example.action.START_FPS_OVERLAY"
        const val ACTION_STOP = "com.example.action.STOP_FPS_OVERLAY"
        const val ACTION_UPDATE_STYLE = "com.example.action.UPDATE_FPS_OVERLAY"

        const val EXTRA_STYLE = "extra_style"
        const val EXTRA_OPACITY = "extra_opacity"
        const val EXTRA_SCALE = "extra_scale"
        const val EXTRA_SHOW_TEMP = "extra_show_temp"
        const val EXTRA_SHOW_RAM = "extra_show_ram"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _userClosedEvent = MutableStateFlow(0L)
        val userClosedEvent: StateFlow<Long> = _userClosedEvent.asStateFlow()

        fun start(
            context: Context,
            style: OverlayHudStyle,
            opacity: Float,
            scale: Float,
            showTemp: Boolean,
            showRam: Boolean
        ): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, FpsOverlayService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STYLE, style.id)
                putExtra(EXTRA_OPACITY, opacity)
                putExtra(EXTRA_SCALE, scale)
                putExtra(EXTRA_SHOW_TEMP, showTemp)
                putExtra(EXTRA_SHOW_RAM, showRam)
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        fun updateStyle(
            context: Context,
            style: OverlayHudStyle,
            opacity: Float,
            scale: Float,
            showTemp: Boolean,
            showRam: Boolean
        ) {
            if (!_isRunning.value) return
            val intent = Intent(context, FpsOverlayService::class.java).apply {
                action = ACTION_UPDATE_STYLE
                putExtra(EXTRA_STYLE, style.id)
                putExtra(EXTRA_OPACITY, opacity)
                putExtra(EXTRA_SCALE, scale)
                putExtra(EXTRA_SHOW_TEMP, showTemp)
                putExtra(EXTRA_SHOW_RAM, showRam)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                // Safe ignore
            }
        }

        fun stop(context: Context) {
            context.getSharedPreferences(OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DESIRED, false)
                .apply()
            try {
                context.stopService(Intent(context, FpsOverlayService::class.java))
            } catch (_: Exception) {
                // Safe ignore
            }
            _isRunning.value = false
        }
    }
}
