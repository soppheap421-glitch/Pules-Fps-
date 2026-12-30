package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BoostLogEntity
import com.example.data.model.PerformanceMode
import com.example.data.model.UserPreferences
import com.example.ui.PulseUiState
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LogsAndSettingsScreen(
    uiState: PulseUiState,
    boostLogs: List<BoostLogEntity>,
    preferences: UserPreferences,
    strings: AppStrings,
    onClearLogs: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleAutoClearCache: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleThermalGuard: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val telemetry = uiState.telemetry
    val isKhmer = preferences.language == AppLanguage.KHMER
    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = strings.logsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.logsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Settings Card
        item {
            SectionHeader(title = strings.settingsTitle)
        }
        item {
            TacticalCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LanguageTogglePill(
                            current = preferences.language,
                            onToggle = onToggleLanguage
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = colors.divider
                    )
                    SettingSwitchRow(
                        title = strings.autoClearCache,
                        subtitle = strings.autoClearCacheSub,
                        checked = preferences.autoClearCache,
                        onCheckedChange = onToggleAutoClearCache,
                        testTag = "switch_auto_cache"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = colors.divider
                    )
                    SettingSwitchRow(
                        title = strings.hapticFeedback,
                        subtitle = strings.hapticFeedbackSub,
                        checked = preferences.hapticFeedback,
                        onCheckedChange = onToggleHaptic,
                        testTag = "switch_haptic"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = colors.divider
                    )
                    SettingSwitchRow(
                        title = strings.thermalGuard,
                        subtitle = strings.thermalGuardSub,
                        checked = preferences.thermalGuard,
                        onCheckedChange = onToggleThermalGuard,
                        testTag = "switch_thermal_guard"
                    )
                }
            }
        }

        // Device Hardware Specs Card
        item {
            SectionHeader(title = strings.deviceSpecs)
        }
        item {
            TacticalCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpecRow("Device", telemetry.deviceModel)
                    SpecRow("OS", telemetry.androidVersion)
                    SpecRow("CPU / ABI", "${telemetry.cpuCores} cores • ${telemetry.abiInfo}")
                    SpecRow("Total RAM", "${telemetry.totalRamMb} MB (${telemetry.ramUsagePercent}% used)")
                    SpecRow("Storage", "${"%.1f".format(telemetry.availableStorageGb)} / ${"%.1f".format(telemetry.totalStorageGb)} GB free")
                    SpecRow("Display", "${telemetry.screenResolution} • ${telemetry.supportedRefreshRates.joinToString("/") { "${it.roundToInt()}Hz" }}")
                }
            }
        }

        // Boost History Section
        item {
            SectionHeader(
                title = "Boost History",
                trailing = {
                    if (boostLogs.isNotEmpty()) {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.clearLogs,
                                tint = colors.crimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.clearLogs, color = colors.crimson)
                        }
                    }
                }
            )
        }

        if (boostLogs.size >= 2) {
            item {
                val scores = boostLogs.take(12).reversed().map { it.readinessScore.toFloat() }
                TacticalCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Readiness Trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Latest ${boostLogs.first().readinessScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.emerald
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SparklineChart(
                            values = scores,
                            lineColor = colors.emerald,
                            maxOverride = 100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (boostLogs.isEmpty()) {
            item {
                TacticalCard(cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.muted
                            )
                        }
                        Text(
                            text = strings.noLogsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(boostLogs, key = { it.id }) { log ->
                val mode = PerformanceMode.fromId(log.modeId)
                TacticalCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.emeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (log.targetAppName.isNotBlank()) Icons.Rounded.Bolt else Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.targetAppName.ifBlank { if (isKhmer) mode.labelKm else mode.labelEn },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${dateFormatter.format(Date(log.timestamp))} • ${log.appsTrimmed} apps • ${log.cacheClearedKb} KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusBadge(
                                text = "+${log.ramFreedMb} MB",
                                color = colors.emerald
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Score ${log.readinessScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.cyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = PulseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = colors.emerald
            )
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
