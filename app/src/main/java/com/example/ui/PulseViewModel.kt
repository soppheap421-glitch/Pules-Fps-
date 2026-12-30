package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PerformanceRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.PulseDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.BoostLogEntity
import com.example.data.model.BoostResult
import com.example.data.model.BoostStepState
import com.example.data.model.DEFAULT_PING_REGIONS
import com.example.data.model.DeviceTelemetry
import com.example.data.model.FpsSnapshot
import com.example.data.model.GameProfileEntity
import com.example.data.model.InstalledAppInfo
import com.example.data.model.OverlayHudStyle
import com.example.data.model.PerformanceMode
import com.example.data.model.PingRegion
import com.example.data.model.PingReport
import com.example.data.model.UserPreferences
import com.example.data.system.ConfigFileFormat
import com.example.data.system.ConfigGenerationOptions
import com.example.data.system.DeviceTelemetryProvider
import com.example.data.system.DeviceTier
import com.example.data.system.FpsConfigGenerator
import com.example.data.system.FpsOverlayService
import com.example.data.system.GameScanner
import com.example.data.system.NetworkPingEngine
import com.example.data.system.OptimizerEngine
import com.example.data.system.SavedConfigFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab {
    BOOST, GAMES, FILES, MONITOR, LOGS
}

data class PulseUiState(
    val selectedTab: AppTab = AppTab.BOOST,
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val selectedMode: PerformanceMode = PerformanceMode.HIGH_FPS,
    val isBoosting: Boolean = false,
    val boostStep: BoostStepState? = null,
    val lastBoostResult: BoostResult? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isScanningApps: Boolean = false,
    val showAddGamesSheet: Boolean = false,
    val selectedPingRegion: PingRegion = DEFAULT_PING_REGIONS.first(),
    val pingReport: PingReport = PingReport(region = DEFAULT_PING_REGIONS.first()),
    val fpsSnapshot: FpsSnapshot = FpsSnapshot(),
    val isStressTestRunning: Boolean = false,
    val stressLoadLevel: Int = 2, // 1=Light, 2=Heavy, 3=Extreme
    val hasOverlayPermission: Boolean = false,
    val isIgnoringBatteryOpt: Boolean = true,
    val showOverlayPermissionDialog: Boolean = false,
    val configOptions: ConfigGenerationOptions = ConfigGenerationOptions(),
    val savedConfigFiles: List<SavedConfigFile> = emptyList(),
    val snackbarMessage: String? = null
)

class PulseViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetryProvider = DeviceTelemetryProvider(application)
    private val optimizerEngine = OptimizerEngine(application, telemetryProvider)
    private val networkPingEngine = NetworkPingEngine()
    private val gameScanner = GameScanner(application)
    private val configGenerator = FpsConfigGenerator(application)
    private val database = PulseDatabase.getInstance(application)
    private val performanceRepo = PerformanceRepository(database)
    private val preferencesRepo = PreferencesRepository(application)

    private var pendingStartOverlayAfterPermission = false

    private val _uiState = MutableStateFlow(
        PulseUiState(
            telemetry = telemetryProvider.snapshot(),
            hasOverlayPermission = Settings.canDrawOverlays(application),
            isIgnoringBatteryOpt = checkIgnoringBatteryOpt(application),
            savedConfigFiles = configGenerator.listSavedConfigs()
        )
    )
    val uiState: StateFlow<PulseUiState> = _uiState.asStateFlow()

    val isSystemOverlayRunning: StateFlow<Boolean> = FpsOverlayService.isRunning

    val preferences: StateFlow<UserPreferences> = preferencesRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val gameProfiles: StateFlow<List<GameProfileEntity>> = performanceRepo.gameProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val boostLogs: StateFlow<List<BoostLogEntity>> = performanceRepo.boostLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        startTelemetryPolling()
        scanInstalledApps()
        viewModelScope.launch {
            preferencesRepo.preferences.collect { prefs ->
                _uiState.update { state ->
                    if (!state.isBoosting) state.copy(selectedMode = prefs.defaultMode) else state
                }
            }
        }
        viewModelScope.launch {
            FpsOverlayService.userClosedEvent.collect { ts ->
                if (ts > 0L) {
                    preferencesRepo.setKeepOverlayEverywhere(false)
                }
            }
        }
    }

    private fun checkIgnoringBatteryOpt(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                val snap = telemetryProvider.snapshot()
                _uiState.update { it.copy(telemetry = snap) }
                delay(2500L)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectMode(mode: PerformanceMode) {
        _uiState.update { it.copy(selectedMode = mode) }
        viewModelScope.launch {
            preferencesRepo.setDefaultMode(mode)
        }
    }

    fun runTurboBoost(targetProfile: GameProfileEntity? = null, launchAfter: Boolean = false) {
        if (_uiState.value.isBoosting) return
        val prefs = preferences.value
        val modeToUse = targetProfile?.let { PerformanceMode.fromId(it.modeId) } ?: _uiState.value.selectedMode

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBoosting = true,
                    boostStep = BoostStepState(
                        labelEn = "Preparing optimization...",
                        labelKm = "កំពុងរៀបចំ...",
                        progress = 0.08f
                    )
                )
            }

            val result = optimizerEngine.runOptimization(
                mode = modeToUse,
                clearCache = prefs.autoClearCache,
                haptic = prefs.hapticFeedback,
                onStep = { step ->
                    _uiState.update { it.copy(boostStep = step) }
                }
            )

            val updatedTelemetry = telemetryProvider.snapshot()
            val lastPing = _uiState.value.pingReport.avgMs
            val measuredFps = _uiState.value.fpsSnapshot.currentFps.toInt()

            performanceRepo.insertBoostLog(
                BoostLogEntity(
                    timestamp = result.timestamp,
                    modeId = modeToUse.id,
                    ramBeforeUsedMb = result.ramBeforeMb,
                    ramAfterUsedMb = result.ramAfterMb,
                    ramFreedMb = result.ramFreedMb,
                    cacheClearedKb = result.cacheClearedKb,
                    appsTrimmed = result.backgroundAppsTrimmed,
                    readinessScore = result.readinessAfter,
                    batteryTempCelsius = updatedTelemetry.batteryTempCelsius,
                    pingMs = lastPing,
                    measuredFps = measuredFps,
                    targetAppName = targetProfile?.displayName.orEmpty()
                )
            )

            if (targetProfile != null) {
                performanceRepo.recordGameBoost(targetProfile.packageName, result.timestamp)
            }

            val msg = if (prefs.language == AppLanguage.KHMER) {
                "បានបង្កើនល្បឿន! RAM សល់បន្ថែម ${result.ramFreedMb} MB"
            } else {
                "Boosted! ${result.ramFreedMb} MB freed • Score ${result.readinessAfter}%"
            }

            _uiState.update {
                it.copy(
                    isBoosting = false,
                    boostStep = null,
                    lastBoostResult = result,
                    telemetry = updatedTelemetry,
                    snackbarMessage = msg
                )
            }

            if (launchAfter && targetProfile != null) {
                // Keep FPS overlay visible over the game if user enabled overlay & has permission
                ensureOverlayActiveForExit()
                delay(220L)
                val launched = gameScanner.launchApp(targetProfile.packageName)
                if (!launched) {
                    val failMsg = if (prefs.language == AppLanguage.KHMER) {
                        "មិនអាចបើក ${targetProfile.displayName} បានទេ"
                    } else {
                        "Unable to launch ${targetProfile.displayName}"
                    }
                    _uiState.update { it.copy(snackbarMessage = failMsg) }
                }
            }
        }
    }

    fun scanInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningApps = true) }
            val apps = gameScanner.scanLaunchableApps()
            _uiState.update { it.copy(installedApps = apps, isScanningApps = false) }
        }
    }

    fun setAddGamesSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showAddGamesSheet = visible) }
        if (visible && _uiState.value.installedApps.isEmpty()) {
            scanInstalledApps()
        }
    }

    fun addOrToggleGameProfile(app: InstalledAppInfo) {
        viewModelScope.launch {
            val existing = gameProfiles.value.firstOrNull { it.packageName == app.packageName }
            if (existing != null) {
                performanceRepo.removeGameProfile(app.packageName)
            } else {
                val mode = _uiState.value.selectedMode
                performanceRepo.saveGameProfile(
                    GameProfileEntity(
                        packageName = app.packageName,
                        displayName = app.appName,
                        modeId = mode.id,
                        targetFps = mode.targetFps
                    )
                )
            }
        }
    }

    fun updateGameProfileMode(profile: GameProfileEntity, mode: PerformanceMode) {
        viewModelScope.launch {
            performanceRepo.saveGameProfile(
                profile.copy(modeId = mode.id, targetFps = mode.targetFps)
            )
        }
    }

    fun removeGameProfile(packageName: String) {
        viewModelScope.launch {
            performanceRepo.removeGameProfile(packageName)
        }
    }

    fun selectPingRegion(region: PingRegion) {
        _uiState.update {
            it.copy(
                selectedPingRegion = region,
                pingReport = PingReport(region = region)
            )
        }
    }

    fun runPingTest() {
        if (_uiState.value.pingReport.isTesting) return
        val region = _uiState.value.selectedPingRegion
        viewModelScope.launch {
            val finalReport = networkPingEngine.runPingTest(region = region) { report ->
                _uiState.update { it.copy(pingReport = report) }
            }
            _uiState.update { it.copy(pingReport = finalReport) }
        }
    }

    fun updateFpsSnapshot(snapshot: FpsSnapshot) {
        _uiState.update { it.copy(fpsSnapshot = snapshot) }
    }

    fun toggleStressTest() {
        _uiState.update { it.copy(isStressTestRunning = !it.isStressTestRunning) }
    }

    fun setStressLoadLevel(level: Int) {
        _uiState.update { it.copy(stressLoadLevel = level.coerceIn(1, 3)) }
    }

    fun clearLogs() {
        viewModelScope.launch {
            performanceRepo.clearLogs()
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepo.setLanguage(language) }
    }

    fun setAutoClearCache(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setAutoClearCache(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setHapticFeedback(enabled) }
    }

    fun setThermalGuard(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setThermalGuard(enabled) }
    }

    fun setFpsOverlayInApp(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setFpsOverlayInApp(enabled) }
    }

    fun setFpsOverlayStyle(style: OverlayHudStyle) {
        viewModelScope.launch {
            preferencesRepo.setFpsOverlayStyle(style)
            val p = preferences.value
            FpsOverlayService.updateStyle(
                getApplication(),
                style = style,
                opacity = p.fpsOverlayOpacity,
                scale = p.fpsOverlayScale,
                showTemp = p.fpsOverlayShowTemp,
                showRam = p.fpsOverlayShowRam
            )
        }
    }

    fun cycleFpsOverlayStyle() {
        val styles = OverlayHudStyle.entries
        val next = styles[(preferences.value.fpsOverlayStyle.ordinal + 1) % styles.size]
        setFpsOverlayStyle(next)
    }

    fun setFpsOverlayOpacity(opacity: Float) {
        viewModelScope.launch {
            preferencesRepo.setFpsOverlayOpacity(opacity)
            val p = preferences.value
            FpsOverlayService.updateStyle(
                getApplication(),
                style = p.fpsOverlayStyle,
                opacity = opacity,
                scale = p.fpsOverlayScale,
                showTemp = p.fpsOverlayShowTemp,
                showRam = p.fpsOverlayShowRam
            )
        }
    }

    fun setFpsOverlayScale(scale: Float) {
        viewModelScope.launch {
            preferencesRepo.setFpsOverlayScale(scale)
            val p = preferences.value
            FpsOverlayService.updateStyle(
                getApplication(),
                style = p.fpsOverlayStyle,
                opacity = p.fpsOverlayOpacity,
                scale = scale,
                showTemp = p.fpsOverlayShowTemp,
                showRam = p.fpsOverlayShowRam
            )
        }
    }

    fun setFpsOverlayShowRam(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setFpsOverlayShowRam(enabled)
            val p = preferences.value
            FpsOverlayService.updateStyle(
                getApplication(),
                style = p.fpsOverlayStyle,
                opacity = p.fpsOverlayOpacity,
                scale = p.fpsOverlayScale,
                showTemp = p.fpsOverlayShowTemp,
                showRam = enabled
            )
        }
    }

    fun setFpsOverlayShowTemp(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setFpsOverlayShowTemp(enabled)
            val p = preferences.value
            FpsOverlayService.updateStyle(
                getApplication(),
                style = p.fpsOverlayStyle,
                opacity = p.fpsOverlayOpacity,
                scale = p.fpsOverlayScale,
                showTemp = enabled,
                showRam = p.fpsOverlayShowRam
            )
        }
    }

    fun toggleSystemFpsOverlay() {
        val ctx = getApplication<Application>()
        val hasPerm = Settings.canDrawOverlays(ctx)
        _uiState.update { it.copy(hasOverlayPermission = hasPerm) }

        if (FpsOverlayService.isRunning.value) {
            pendingStartOverlayAfterPermission = false
            FpsOverlayService.stop(ctx)
            viewModelScope.launch { preferencesRepo.setKeepOverlayEverywhere(false) }
            return
        }

        if (!hasPerm) {
            pendingStartOverlayAfterPermission = true
            _uiState.update { it.copy(showOverlayPermissionDialog = true) }
            return
        }

        pendingStartOverlayAfterPermission = false
        startSystemOverlayInternal(ctx)
    }

    private fun startSystemOverlayInternal(ctx: Application) {
        val p = preferences.value
        val started = FpsOverlayService.start(
            context = ctx,
            style = p.fpsOverlayStyle,
            opacity = p.fpsOverlayOpacity,
            scale = p.fpsOverlayScale,
            showTemp = p.fpsOverlayShowTemp,
            showRam = p.fpsOverlayShowRam
        )
        if (started) {
            viewModelScope.launch { preferencesRepo.setKeepOverlayEverywhere(true) }
            _uiState.update {
                it.copy(
                    snackbarMessage = if (p.language == AppLanguage.KHMER) {
                        "FPS កំពុងបង្ហាញគ្រប់កន្លែង — អាចចេញក្រៅ App បាន"
                    } else {
                        "FPS HUD active everywhere — safe to leave the app"
                    }
                )
            }
        }
    }

    fun ensureOverlayActiveForExit() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) return
        if (preferences.value.keepOverlayEverywhere && !FpsOverlayService.isRunning.value) {
            val p = preferences.value
            FpsOverlayService.start(
                context = ctx,
                style = p.fpsOverlayStyle,
                opacity = p.fpsOverlayOpacity,
                scale = p.fpsOverlayScale,
                showTemp = p.fpsOverlayShowTemp,
                showRam = p.fpsOverlayShowRam
            )
        }
    }

    fun openBatteryOptimizationSettings() {
        val ctx = getApplication<Application>()
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            optimizerEngine.openBatterySettings()
        }
    }

    fun dismissOverlayPermissionDialog() {
        pendingStartOverlayAfterPermission = false
        _uiState.update { it.copy(showOverlayPermissionDialog = false) }
    }

    fun openOverlayPermissionSettings() {
        _uiState.update { it.copy(showOverlayPermissionDialog = false) }
        val ctx = getApplication<Application>()
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${ctx.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        } catch (_: Exception) {
            try {
                ctx.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    // --- FPS Helper Config File Generator ---

    fun detectDeviceTier(): DeviceTier = configGenerator.classifyDevice(_uiState.value.telemetry)

    fun buildConfigFileName(): String = configGenerator.buildFileName(
        _uiState.value.configOptions,
        _uiState.value.telemetry
    )

    fun buildConfigPreview(): String = configGenerator.generateContent(
        options = _uiState.value.configOptions,
        telemetry = _uiState.value.telemetry,
        preferences = preferences.value,
        gameProfiles = gameProfiles.value
    )

    fun computeEffectiveConfigFps(): Int = configGenerator.computeEffectiveFps(
        _uiState.value.configOptions,
        _uiState.value.telemetry
    )

    fun updateConfigOptions(transform: (ConfigGenerationOptions) -> ConfigGenerationOptions) {
        _uiState.update { it.copy(configOptions = transform(it.configOptions)) }
    }

    fun applyAutoRecommendedConfig() {
        val recommended = configGenerator.recommendMode(_uiState.value.telemetry)
        _uiState.update {
            it.copy(
                configOptions = it.configOptions.copy(targetMode = recommended),
                snackbarMessage = if (preferences.value.language == AppLanguage.KHMER) {
                    "បានជ្រើសរើសទម្រង់ ${recommended.labelKm} (${recommended.targetFps} FPS) ស្វ័យប្រវត្តិ"
                } else {
                    "Auto-selected ${recommended.labelEn} (${recommended.targetFps} FPS)"
                }
            )
        }
    }

    fun saveConfigFileInternal(): SavedConfigFile {
        val fileName = buildConfigFileName()
        val content = buildConfigPreview()
        val saved = configGenerator.saveInternalConfig(fileName, content)
        val refreshed = configGenerator.listSavedConfigs()
        _uiState.update {
            it.copy(
                savedConfigFiles = refreshed,
                snackbarMessage = if (preferences.value.language == AppLanguage.KHMER) {
                    "បានរក្សាទុក $fileName"
                } else {
                    "Saved $fileName"
                }
            )
        }
        return saved
    }

    fun shareCurrentConfigFile() {
        val saved = saveConfigFileInternal()
        configGenerator.shareFile(saved.file, saved.format)
    }

    fun shareSavedConfigFile(saved: SavedConfigFile) {
        val ok = configGenerator.shareFile(saved.file, saved.format)
        if (!ok) {
            _uiState.update { it.copy(snackbarMessage = "Unable to share file") }
        }
    }

    fun deleteSavedConfigFile(saved: SavedConfigFile) {
        configGenerator.deleteSavedConfig(saved.file)
        _uiState.update { it.copy(savedConfigFiles = configGenerator.listSavedConfigs()) }
    }

    fun exportConfigToDocumentUri(uri: Uri) {
        val content = buildConfigPreview()
        val ok = configGenerator.writeToDocumentUri(uri, content)
        val isKm = preferences.value.language == AppLanguage.KHMER
        _uiState.update {
            it.copy(
                snackbarMessage = when {
                    ok && isKm -> "បាន Export ឯកសារជោគជ័យ"
                    ok -> "Exported FPS helper file"
                    isKm -> "មិនអាច Export ឯកសារបានទេ"
                    else -> "Failed to export file"
                }
            )
        }
    }

    fun importConfigFromDocumentUri(uri: Uri) {
        val raw = configGenerator.readFromDocumentUri(uri)
        val isKm = preferences.value.language == AppLanguage.KHMER
        if (raw == null) {
            _uiState.update {
                it.copy(snackbarMessage = if (isKm) "មិនអាចអានឯកសារបានទេ" else "Could not read file")
            }
            return
        }
        val imported = configGenerator.parseImportedJson(raw)
        if (imported == null) {
            _uiState.update {
                it.copy(
                    snackbarMessage = if (isKm) {
                        "សូមជ្រើសរើសឯកសារ .json របស់ PulseFPS"
                    } else {
                        "Select a valid PulseFPS .json profile"
                    }
                )
            }
            return
        }
        imported.mode?.let { selectMode(it) }
        imported.hudStyle?.let { setFpsOverlayStyle(it) }
        imported.hudOpacity?.let { setFpsOverlayOpacity(it) }
        imported.hudScale?.let { setFpsOverlayScale(it) }
        imported.showRam?.let { setFpsOverlayShowRam(it) }
        imported.showTemp?.let { setFpsOverlayShowTemp(it) }
        _uiState.update {
            it.copy(
                snackbarMessage = if (isKm) {
                    "បាននាំចូល ${imported.profileName} ជោគជ័យ"
                } else {
                    "Imported ${imported.profileName}"
                }
            )
        }
    }

    fun notifyCopied() {
        _uiState.update {
            it.copy(
                snackbarMessage = if (preferences.value.language == AppLanguage.KHMER) {
                    "បានចម្លងមាតិកា File រួចរាល់"
                } else {
                    "Copied helper config to clipboard"
                }
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun openDisplaySettings() = optimizerEngine.openDisplaySettings()
    fun openDndAccessSettings() = optimizerEngine.openDndAccessSettings()
    fun openBatterySettings() = optimizerEngine.openBatterySettings()
    fun openWifiSettings() = optimizerEngine.openWifiSettings()
    fun openAppDetails(packageName: String) = optimizerEngine.openAppDetails(packageName)
    fun refreshTelemetryNow() {
        val ctx = getApplication<Application>()
        val hasPerm = Settings.canDrawOverlays(ctx)
        val ignoringBattery = checkIgnoringBatteryOpt(ctx)
        _uiState.update {
            it.copy(
                telemetry = telemetryProvider.snapshot(),
                hasOverlayPermission = hasPerm,
                isIgnoringBatteryOpt = ignoringBattery,
                savedConfigFiles = configGenerator.listSavedConfigs()
            )
        }
        if (pendingStartOverlayAfterPermission && hasPerm && !FpsOverlayService.isRunning.value) {
            pendingStartOverlayAfterPermission = false
            startSystemOverlayInternal(ctx)
        } else if (hasPerm && preferences.value.keepOverlayEverywhere && !FpsOverlayService.isRunning.value) {
            startSystemOverlayInternal(ctx)
        }
    }
}
