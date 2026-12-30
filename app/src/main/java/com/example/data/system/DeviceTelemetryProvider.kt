package com.example.data.system

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.view.Display
import com.example.data.model.DeviceTelemetry
import com.example.data.model.NetworkTransport
import com.example.data.model.ThermalState
import kotlin.math.roundToInt

class DeviceTelemetryProvider(private val context: Context) {

    fun snapshot(): DeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availableRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availableRamMb).coerceAtLeast(0L)
        val ramUsagePercent = if (totalRamMb > 0L) {
            ((usedRamMb.toDouble() / totalRamMb.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        // Storage via StatFs
        val statFs = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val totalStorageBytes = statFs?.totalBytes ?: 0L
        val availableStorageBytes = statFs?.availableBytes ?: 0L
        val totalStorageGb = totalStorageBytes / (1024f * 1024f * 1024f)
        val availableStorageGb = availableStorageBytes / (1024f * 1024f * 1024f)
        val storageUsagePercent = if (totalStorageBytes > 0L) {
            (((totalStorageBytes - availableStorageBytes).toDouble() / totalStorageBytes.toDouble()) * 100.0)
                .roundToInt().coerceIn(0, 100)
        } else 0

        // Battery sticky intent
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPercent = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 0
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempCelsius = rawTemp / 10f
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        // Power & Thermal status
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = pm?.isPowerSaveMode == true
        val thermalState = resolveThermalState(pm, batteryTempCelsius)

        // Display refresh rate & supported modes (using DisplayManager per modern API guidelines)
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val currentHz = display?.refreshRate ?: 60f
        val modes = display?.supportedModes?.toList().orEmpty()
        val rates = modes
            .map { (it.refreshRate * 10f).roundToInt() / 10f }
            .distinct()
            .sorted()
            .ifEmpty { listOf(currentHz) }
        val maxHz = rates.maxOrNull() ?: currentHz
        val resolution = display?.mode?.let { "${it.physicalWidth}×${it.physicalHeight}" } ?: "—"

        // Network capabilities
        val (transport, downlinkMbps) = readNetworkState()

        // Notification policy / DND
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val hasDndAccess = nm?.isNotificationPolicyAccessGranted == true
        val isDndEnabled = nm?.currentInterruptionFilter?.let {
            it != NotificationManager.INTERRUPTION_FILTER_ALL
        } ?: false

        // Device metadata
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = "$manufacturer ${Build.MODEL}"
        val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"

        val readiness = computeReadinessScore(
            ramUsagePercent = ramUsagePercent,
            thermalState = thermalState,
            batteryPercent = batteryPercent,
            isPowerSave = isPowerSave,
            storageUsagePercent = storageUsagePercent,
            networkTransport = transport,
            isDndEnabled = isDndEnabled
        )

        return DeviceTelemetry(
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            usedRamMb = usedRamMb,
            ramUsagePercent = ramUsagePercent,
            isLowMemory = memInfo.lowMemory,
            totalStorageGb = totalStorageGb,
            availableStorageGb = availableStorageGb,
            storageUsagePercent = storageUsagePercent,
            batteryPercent = batteryPercent,
            batteryTempCelsius = batteryTempCelsius,
            isCharging = isCharging,
            isPowerSaveMode = isPowerSave,
            thermalState = thermalState,
            currentRefreshRateHz = currentHz,
            maxSupportedRefreshRateHz = maxHz,
            supportedRefreshRates = rates,
            screenResolution = resolution,
            networkTransport = transport,
            downlinkMbps = downlinkMbps,
            isDndEnabled = isDndEnabled,
            hasDndPolicyAccess = hasDndAccess,
            cpuCores = cpuCores,
            deviceModel = model,
            androidVersion = androidVersion,
            abiInfo = abi,
            readinessScore = readiness
        )
    }

    private fun resolveThermalState(pm: PowerManager?, tempC: Float): ThermalState {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            return when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> if (tempC >= 39f) ThermalState.LIGHT else ThermalState.COOL
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.CRITICAL
                else -> ThermalState.COOL
            }
        }
        return when {
            tempC >= 45f -> ThermalState.CRITICAL
            tempC >= 42f -> ThermalState.SEVERE
            tempC >= 39f -> ThermalState.MODERATE
            tempC >= 36f -> ThermalState.LIGHT
            else -> ThermalState.COOL
        }
    }

    private fun readNetworkState(): Pair<NetworkTransport, Int> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkTransport.OFFLINE to 0
        val activeNetwork = cm.activeNetwork ?: return NetworkTransport.OFFLINE to 0
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkTransport.OFFLINE to 0
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
            else -> NetworkTransport.OFFLINE
        }
        val mbps = (caps.linkDownstreamBandwidthKbps / 1000).coerceAtLeast(0)
        return transport to mbps
    }

    private fun computeReadinessScore(
        ramUsagePercent: Int,
        thermalState: ThermalState,
        batteryPercent: Int,
        isPowerSave: Boolean,
        storageUsagePercent: Int,
        networkTransport: NetworkTransport,
        isDndEnabled: Boolean
    ): Int {
        var score = 100
        // RAM pressure penalty
        if (ramUsagePercent > 45) {
            score -= ((ramUsagePercent - 45) * 0.55f).roundToInt()
        }
        // Thermal penalty
        score -= when (thermalState) {
            ThermalState.COOL -> 0
            ThermalState.LIGHT -> 5
            ThermalState.MODERATE -> 14
            ThermalState.SEVERE -> 26
            ThermalState.CRITICAL -> 40
        }
        // Power save & low battery
        if (isPowerSave) score -= 12
        if (batteryPercent in 1..20) score -= 10
        // Storage saturation
        if (storageUsagePercent > 85) score -= (storageUsagePercent - 85)
        // Connectivity bonus/penalty
        if (networkTransport == NetworkTransport.OFFLINE) score -= 5
        // Focus bonus
        if (isDndEnabled) score += 4
        return score.coerceIn(15, 100)
    }
}
