package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BoostResult
import com.example.data.model.PerformanceMode
import com.example.data.model.ThermalState
import com.example.data.model.UserPreferences
import com.example.ui.PulseUiState
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ReadinessGaugeOrb
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import kotlin.math.roundToInt

@Composable
fun BoostDashboardScreen(
    uiState: PulseUiState,
    preferences: UserPreferences,
    isSystemOverlayRunning: Boolean,
    strings: AppStrings,
    onSelectMode: (PerformanceMode) -> Unit,
    onBoostClick: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleInAppHud: (Boolean) -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenDnd: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenWifi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val telemetry = uiState.telemetry
    val isKhmer = preferences.language == AppLanguage.KHMER

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Pulse",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "FPS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.emerald
                        )
                    }
                    Text(
                        text = strings.appTagline,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LanguageTogglePill(
                    current = preferences.language,
                    onToggle = onToggleLanguage
                )
            }
        }

        // Hero Boost Hub Card with Generated Carbon-Hex Banner
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_hero_boost_banner)
            } else null

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.isBoosting) colors.cyan.copy(alpha = 0.65f) else colors.border
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_hero_boost_banner,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                text = "${telemetry.currentRefreshRateHz.roundToInt()} Hz • ${telemetry.cpuCores} CORES",
                                color = colors.cyan
                            )
                            StatusBadge(
                                text = if (isKhmer) uiState.selectedMode.labelKm else uiState.selectedMode.labelEn,
                                color = colors.emerald
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        ReadinessGaugeOrb(
                            score = telemetry.readinessScore,
                            label = if (uiState.isBoosting) strings.boosting else strings.readinessLabel,
                            isBoosting = uiState.isBoosting,
                            boostProgress = uiState.boostStep?.progress ?: 0f
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AnimatedVisibility(
                            visible = uiState.isBoosting && uiState.boostStep != null,
                            enter = fadeIn() + expandVertically()
                        ) {
                            uiState.boostStep?.let { step ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isKhmer) step.labelKm else step.labelEn,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.cyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { step.progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = colors.cyan,
                                        trackColor = colors.border
                                    )
                                    if (step.detail.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = step.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onBoostClick,
                            enabled = !uiState.isBoosting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("turbo_boost_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = colors.cyanContainer,
                                disabledContentColor = colors.cyan
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    uiState.isBoosting -> strings.boosting
                                    uiState.lastBoostResult != null -> strings.boostAgain
                                    else -> strings.boostNow
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Smart Thermal / Power Saver Alerts
        if (preferences.thermalGuard && telemetry.thermalState.severity >= ThermalState.MODERATE.severity) {
            item {
                AlertBannerCard(
                    text = strings.coolingAlert,
                    accentColor = colors.crimson,
                    icon = Icons.Rounded.Warning
                )
            }
        }
        if (telemetry.isPowerSaveMode) {
            item {
                AlertBannerCard(
                    text = strings.powerSaveWarning,
                    accentColor = colors.amber,
                    icon = Icons.Rounded.PowerSettingsNew,
                    onClick = onOpenBattery
                )
            }
        }

        // Last Boost Result Card
        uiState.lastBoostResult?.let { result ->
            item {
                BoostResultSummaryCard(result = result, strings = strings)
            }
        }

        // Quick FPS On Display Toggle Card
        item {
            TacticalCard(
                cornerRadius = 18.dp,
                borderColor = if (isSystemOverlayRunning || preferences.fpsOverlayInApp) {
                    colors.emerald.copy(alpha = 0.45f)
                } else {
                    colors.border
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.emeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = strings.fpsOnDisplayTitle,
                            tint = colors.emerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.fpsOnDisplayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isSystemOverlayRunning) strings.overAppsHudSubOn else strings.fpsOnDisplaySub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSystemOverlayRunning) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = isSystemOverlayRunning,
                        onCheckedChange = { onToggleSystemOverlay() },
                        modifier = Modifier.testTag("dashboard_fps_overlay_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = colors.emerald
                        )
                    )
                }
            }
        }

        // Live Hardware Telemetry Grid
        item {
            SectionHeader(title = strings.liveTelemetry)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val ramColor = when {
                        telemetry.ramUsagePercent >= 82 -> colors.crimson
                        telemetry.ramUsagePercent >= 65 -> colors.amber
                        else -> colors.emerald
                    }
                    MetricMiniTile(
                        icon = Icons.Rounded.Memory,
                        label = strings.ramUsage,
                        value = "${telemetry.ramUsagePercent}%",
                        subValue = "${telemetry.availableRamMb} MB free / ${telemetry.totalRamMb} MB",
                        accentColor = ramColor,
                        progress = telemetry.ramUsagePercent / 100f,
                        modifier = Modifier.weight(1f)
                    )
                    val tempColor = when (telemetry.thermalState) {
                        ThermalState.COOL -> colors.emerald
                        ThermalState.LIGHT -> colors.cyan
                        ThermalState.MODERATE -> colors.amber
                        ThermalState.SEVERE, ThermalState.CRITICAL -> colors.crimson
                    }
                    MetricMiniTile(
                        icon = Icons.Rounded.Thermostat,
                        label = strings.batteryTemp,
                        value = if (telemetry.batteryTempCelsius > 0f) {
                            "${"%.1f".format(telemetry.batteryTempCelsius)}°C"
                        } else "—",
                        subValue = if (isKhmer) telemetry.thermalState.labelKm else telemetry.thermalState.labelEn,
                        accentColor = tempColor,
                        progress = (telemetry.batteryTempCelsius / 50f).coerceIn(0f, 1f),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniTile(
                        icon = Icons.Rounded.Speed,
                        label = strings.displayRate,
                        value = "${telemetry.currentRefreshRateHz.roundToInt()} Hz",
                        subValue = "Max ${telemetry.maxSupportedRefreshRateHz.roundToInt()} Hz • ${telemetry.screenResolution}",
                        accentColor = colors.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        icon = Icons.Rounded.Storage,
                        label = strings.storageFree,
                        value = "${"%.1f".format(telemetry.availableStorageGb)} GB",
                        subValue = "${telemetry.storageUsagePercent}% used",
                        accentColor = if (telemetry.storageUsagePercent > 85) colors.amber else colors.emerald,
                        progress = telemetry.storageUsagePercent / 100f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniTile(
                        icon = Icons.Rounded.BatteryChargingFull,
                        label = "Battery",
                        value = "${telemetry.batteryPercent}%",
                        subValue = if (telemetry.isCharging) "Charging" else "On battery",
                        accentColor = if (telemetry.batteryPercent <= 20) colors.crimson else colors.emerald,
                        progress = telemetry.batteryPercent / 100f,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        icon = Icons.Rounded.NetworkCheck,
                        label = strings.networkStatus,
                        value = if (isKhmer) telemetry.networkTransport.labelKm else telemetry.networkTransport.labelEn,
                        subValue = if (telemetry.downlinkMbps > 0) "${telemetry.downlinkMbps} Mbps link" else "Ready to ping",
                        accentColor = colors.cyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Performance Profile Selector
        item {
            SectionHeader(title = strings.selectMode)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = PerformanceMode.entries
                for (rowModes in modes.chunked(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (mode in rowModes) {
                            val selected = uiState.selectedMode == mode
                            val modeColor = when (mode) {
                                PerformanceMode.ESPORTS_MAX -> colors.emerald
                                PerformanceMode.HIGH_FPS -> colors.cyan
                                PerformanceMode.BALANCED -> MaterialTheme.colorScheme.onSurfaceVariant
                                PerformanceMode.COOLER_GUARD -> colors.amber
                            }
                            TacticalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_card_${mode.id}"),
                                borderColor = if (selected) modeColor else colors.border,
                                containerColor = if (selected) modeColor.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.surface,
                                cornerRadius = 16.dp,
                                onClick = { onSelectMode(mode) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${mode.targetFps} FPS",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = modeColor
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = modeColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isKhmer) mode.labelKm else mode.labelEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isKhmer) mode.descKm else mode.descEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // System Tuning Shortcuts
        item {
            SectionHeader(title = strings.quickActions)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.DisplaySettings,
                        title = strings.displaySettingsTitle,
                        subtitle = strings.displaySettingsSub,
                        accentColor = colors.cyan,
                        onClick = onOpenDisplay,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_display_button")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        title = strings.focusModeTitle,
                        subtitle = if (telemetry.isDndEnabled) strings.focusModeOn else strings.focusModeOff,
                        accentColor = if (telemetry.isDndEnabled) colors.emerald else colors.amber,
                        onClick = onOpenDnd,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_dnd_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = strings.batteryTitle,
                        subtitle = strings.batterySub,
                        accentColor = colors.emerald,
                        onClick = onOpenBattery,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_battery_button")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Wifi,
                        title = strings.wifiTitle,
                        subtitle = strings.wifiSub,
                        accentColor = colors.cyan,
                        onClick = onOpenWifi,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_wifi_button")
                    )
                }
            }
        }

        // Transparent Play-Compliant Notice
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.transparentNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BoostResultSummaryCard(
    result: BoostResult,
    strings: AppStrings
) {
    val colors = PulseTheme.colors
    TacticalCard(
        borderColor = colors.emerald.copy(alpha = 0.5f),
        containerColor = colors.emeraldContainer.copy(alpha = 0.6f),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.emerald.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = strings.boostComplete,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.emerald
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${result.readinessBefore}% → ${result.readinessAfter}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResultStat(label = strings.ramFreedLabel, value = "${result.ramFreedMb} MB", color = colors.emerald)
                ResultStat(label = strings.cacheClearedLabel, value = "${result.cacheClearedKb} KB", color = colors.cyan)
                ResultStat(label = strings.appsTrimmedLabel, value = "${result.backgroundAppsTrimmed}", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TacticalCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AlertBannerCard(
    text: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: (() -> Unit)? = null
) {
    TacticalCard(
        borderColor = accentColor.copy(alpha = 0.6f),
        containerColor = accentColor.copy(alpha = 0.12f),
        cornerRadius = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
