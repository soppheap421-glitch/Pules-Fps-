package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.system.FpsMonitor
import com.example.ui.AppTab
import com.example.ui.PulseViewModel
import com.example.ui.components.FloatingFpsOverlayPill
import com.example.ui.components.OverlayPermissionDialog
import com.example.ui.screens.BoostDashboardScreen
import com.example.ui.screens.ConfigFileScreen
import com.example.ui.screens.GamesLibraryScreen
import com.example.ui.screens.LogsAndSettingsScreen
import com.example.ui.screens.MonitorLabScreen
import com.example.ui.strings.stringsFor
import com.example.ui.theme.PulseFpsTheme
import com.example.ui.theme.PulseTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PulseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            PulseFpsTheme(useKhmerFont = preferences.language == AppLanguage.KHMER) {
                PulseAppRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun PulseAppRoot(viewModel: PulseViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isSystemOverlayRunning by viewModel.isSystemOverlayRunning.collectAsStateWithLifecycle()
    val gameProfiles by viewModel.gameProfiles.collectAsStateWithLifecycle()
    val boostLogs by viewModel.boostLogs.collectAsStateWithLifecycle()
    val strings = remember(preferences.language) { stringsFor(preferences.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = PulseTheme.colors

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.toggleSystemFpsOverlay()
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            viewModel.exportConfigToDocumentUri(uri)
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importConfigFromDocumentUri(uri)
        }
    }

    val handleToggleSystemOverlay = remember(context) {
        {
            val runningNow = viewModel.isSystemOverlayRunning.value
            val hasOverlayNow = viewModel.uiState.value.hasOverlayPermission
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !runningNow &&
                hasOverlayNow &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.toggleSystemFpsOverlay()
            }
        }
    }

    // Back button returns to Boost home tab from secondary tabs
    BackHandler(enabled = uiState.selectedTab != AppTab.BOOST) {
        viewModel.selectTab(AppTab.BOOST)
    }

    // Real Choreographer FPS monitor bound to lifecycle
    val lifecycleOwner = LocalLifecycleOwner.current
    val fpsMonitor = remember {
        FpsMonitor(
            targetHzProvider = { viewModel.uiState.value.telemetry.currentRefreshRateHz.coerceAtLeast(30f) },
            onSnapshot = { snapshot -> viewModel.updateFpsSnapshot(snapshot) }
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshTelemetryNow()
                    fpsMonitor.start()
                }
                Lifecycle.Event.ON_PAUSE -> fpsMonitor.stop()
                Lifecycle.Event.ON_STOP -> viewModel.ensureOverlayActiveForExit()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            fpsMonitor.stop()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val navItems = remember(strings) {
        listOf(
            NavItem(AppTab.BOOST, strings.navBoost, Icons.Rounded.Bolt, Icons.Outlined.Bolt, "nav_boost"),
            NavItem(AppTab.GAMES, strings.navGames, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
            NavItem(AppTab.FILES, strings.navFiles, Icons.Rounded.Description, Icons.Outlined.Description, "nav_files"),
            NavItem(AppTab.MONITOR, strings.navMonitor, Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_monitor"),
            NavItem(AppTab.LOGS, strings.navLogs, Icons.Rounded.History, Icons.Outlined.History, "nav_logs")
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.emerald,
                                    selectedTextColor = colors.emerald,
                                    indicatorColor = colors.emeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.emerald,
                                    selectedTextColor = colors.emerald,
                                    indicatorColor = colors.emeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (uiState.selectedTab) {
                        AppTab.BOOST -> BoostDashboardScreen(
                            uiState = uiState,
                            preferences = preferences,
                            isSystemOverlayRunning = isSystemOverlayRunning,
                            strings = strings,
                            onSelectMode = viewModel::selectMode,
                            onBoostClick = { viewModel.runTurboBoost() },
                            onToggleLanguage = viewModel::setLanguage,
                            onToggleInAppHud = viewModel::setFpsOverlayInApp,
                            onToggleSystemOverlay = handleToggleSystemOverlay,
                            onOpenDisplay = viewModel::openDisplaySettings,
                            onOpenDnd = viewModel::openDndAccessSettings,
                            onOpenBattery = viewModel::openBatterySettings,
                            onOpenWifi = viewModel::openWifiSettings,
                            modifier = contentModifier
                        )
                        AppTab.GAMES -> GamesLibraryScreen(
                            uiState = uiState,
                            gameProfiles = gameProfiles,
                            preferences = preferences,
                            strings = strings,
                            onOpenAddSheet = { viewModel.setAddGamesSheetVisible(true) },
                            onCloseAddSheet = { viewModel.setAddGamesSheetVisible(false) },
                            onToggleAddApp = viewModel::addOrToggleGameProfile,
                            onRescanApps = viewModel::scanInstalledApps,
                            onUpdateProfileMode = viewModel::updateGameProfileMode,
                            onBoostAndLaunch = { profile -> viewModel.runTurboBoost(targetProfile = profile, launchAfter = true) },
                            onRemoveProfile = viewModel::removeGameProfile,
                            onOpenAppSettings = viewModel::openAppDetails,
                            modifier = contentModifier
                        )
                        AppTab.FILES -> {
                            val tier = remember(uiState.telemetry) { viewModel.detectDeviceTier() }
                            val effectiveFps = remember(uiState.configOptions, uiState.telemetry) {
                                viewModel.computeEffectiveConfigFps()
                            }
                            val fileNamePreview = remember(uiState.configOptions, uiState.telemetry) {
                                viewModel.buildConfigFileName()
                            }
                            val fileContentPreview = remember(
                                uiState.configOptions,
                                uiState.telemetry,
                                preferences,
                                gameProfiles
                            ) {
                                viewModel.buildConfigPreview()
                            }
                            ConfigFileScreen(
                                uiState = uiState,
                                preferences = preferences,
                                deviceTier = tier,
                                effectiveFps = effectiveFps,
                                fileNamePreview = fileNamePreview,
                                fileContentPreview = fileContentPreview,
                                strings = strings,
                                onUpdateOptions = viewModel::updateConfigOptions,
                                onAutoDetect = viewModel::applyAutoRecommendedConfig,
                                onSaveInternal = { viewModel.saveConfigFileInternal() },
                                onExportDevice = { exportDocumentLauncher.launch(fileNamePreview) },
                                onShareCurrent = viewModel::shareCurrentConfigFile,
                                onImportJson = {
                                    importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onCopied = viewModel::notifyCopied,
                                onShareSaved = viewModel::shareSavedConfigFile,
                                onDeleteSaved = viewModel::deleteSavedConfigFile,
                                modifier = contentModifier
                            )
                        }
                        AppTab.MONITOR -> MonitorLabScreen(
                            uiState = uiState,
                            preferences = preferences,
                            isSystemOverlayRunning = isSystemOverlayRunning,
                            strings = strings,
                            onToggleInAppHud = viewModel::setFpsOverlayInApp,
                            onToggleSystemOverlay = handleToggleSystemOverlay,
                            onOpenBatteryOpt = viewModel::openBatteryOptimizationSettings,
                            onSelectHudStyle = viewModel::setFpsOverlayStyle,
                            onHudOpacityChange = viewModel::setFpsOverlayOpacity,
                            onHudScaleChange = viewModel::setFpsOverlayScale,
                            onToggleHudRam = viewModel::setFpsOverlayShowRam,
                            onToggleHudTemp = viewModel::setFpsOverlayShowTemp,
                            onToggleStressTest = viewModel::toggleStressTest,
                            onSetStressLoad = viewModel::setStressLoadLevel,
                            onSelectPingRegion = viewModel::selectPingRegion,
                            onRunPingTest = viewModel::runPingTest,
                            modifier = contentModifier
                        )
                        AppTab.LOGS -> LogsAndSettingsScreen(
                            uiState = uiState,
                            boostLogs = boostLogs,
                            preferences = preferences,
                            strings = strings,
                            onClearLogs = viewModel::clearLogs,
                            onToggleLanguage = viewModel::setLanguage,
                            onToggleAutoClearCache = viewModel::setAutoClearCache,
                            onToggleHaptic = viewModel::setHapticFeedback,
                            onToggleThermalGuard = viewModel::setThermalGuard,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }

        // Draggable in-app FPS On Display floating HUD pill (hidden when global overlay is already showing everywhere)
        if (preferences.fpsOverlayInApp && !isSystemOverlayRunning) {
            FloatingFpsOverlayPill(
                fpsSnapshot = uiState.fpsSnapshot,
                telemetry = uiState.telemetry,
                preferences = preferences,
                containerWidthPx = constraints.maxWidth.toFloat(),
                containerHeightPx = constraints.maxHeight.toFloat(),
                onCycleStyle = viewModel::cycleFpsOverlayStyle,
                onPopOutGlobal = handleToggleSystemOverlay,
                onDismiss = { viewModel.setFpsOverlayInApp(false) }
            )
        }

        if (uiState.showOverlayPermissionDialog) {
            OverlayPermissionDialog(
                strings = strings,
                onConfirmOpenSettings = viewModel::openOverlayPermissionSettings,
                onDismiss = viewModel::dismissOverlayPermissionDialog
            )
        }
    }
}
