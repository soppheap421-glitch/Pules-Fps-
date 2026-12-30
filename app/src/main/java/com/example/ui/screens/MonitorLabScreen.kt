package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DEFAULT_PING_REGIONS
import com.example.data.model.OverlayHudStyle
import com.example.data.model.PingRegion
import com.example.data.model.UserPreferences
import com.example.ui.PulseUiState
import com.example.ui.components.FpsOnDisplayControlCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MonitorLabScreen(
    uiState: PulseUiState,
    preferences: UserPreferences,
    isSystemOverlayRunning: Boolean,
    strings: AppStrings,
    onToggleInAppHud: (Boolean) -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenBatteryOpt: () -> Unit,
    onSelectHudStyle: (OverlayHudStyle) -> Unit,
    onHudOpacityChange: (Float) -> Unit,
    onHudScaleChange: (Float) -> Unit,
    onToggleHudRam: (Boolean) -> Unit,
    onToggleHudTemp: (Boolean) -> Unit,
    onToggleStressTest: () -> Unit,
    onSetStressLoad: (Int) -> Unit,
    onSelectPingRegion: (PingRegion) -> Unit,
    onRunPingTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val fps = uiState.fpsSnapshot
    val ping = uiState.pingReport
    val isKhmer = preferences.language == AppLanguage.KHMER

    val fpsColor = when {
        fps.currentFps >= fps.targetHz * 0.85f -> colors.emerald
        fps.currentFps >= fps.targetHz * 0.6f -> colors.amber
        else -> colors.crimson
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Header
        item {
            Column {
                Text(
                    text = strings.monitorTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.monitorSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live FPS HUD Card
        item {
            TacticalCard(cornerRadius = 22.dp, borderColor = fpsColor.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.liveFpsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${fps.currentFps.roundToInt()}",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 48.sp
                                    ),
                                    color = fpsColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "/ ${fps.targetHz.roundToInt()} Hz",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                            }
                        }
                        StatusBadge(
                            text = "${strings.stabilityLabel} ${fps.stabilityPercent}%",
                            color = if (fps.stabilityPercent >= 90) colors.emerald else colors.amber
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Real frame time sparkline
                    SparklineChart(
                        values = fps.frameTimeHistoryMs,
                        lineColor = colors.cyan,
                        referenceLineValue = 16.67f,
                        referenceLineColor = colors.amber.copy(alpha = 0.65f),
                        maxOverride = 40f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HudStat(strings.avgFpsLabel, "${fps.avgFps.roundToInt()}", colors.emerald)
                        HudStat(strings.lowOnePercentLabel, "${fps.onePercentLowFps.roundToInt()}", colors.cyan)
                        HudStat(strings.frameTimeLabel, "${"%.1f".format(fps.frameTimeMs)}ms", MaterialTheme.colorScheme.onSurface)
                        HudStat(strings.jankFramesLabel, "${fps.jankFrames}", if (fps.jankFrames > 5) colors.amber else colors.emerald)
                    }
                }
            }
        }

        // FPS On Display Floating HUD Controls
        item {
            FpsOnDisplayControlCard(
                fpsSnapshot = uiState.fpsSnapshot,
                telemetry = uiState.telemetry,
                preferences = preferences,
                isSystemOverlayRunning = isSystemOverlayRunning,
                hasOverlayPermission = uiState.hasOverlayPermission,
                isIgnoringBatteryOpt = uiState.isIgnoringBatteryOpt,
                strings = strings,
                onToggleInApp = onToggleInAppHud,
                onToggleSystemOverlay = onToggleSystemOverlay,
                onOpenBatteryOpt = onOpenBatteryOpt,
                onSelectStyle = onSelectHudStyle,
                onOpacityChange = onHudOpacityChange,
                onScaleChange = onHudScaleChange,
                onToggleShowRam = onToggleHudRam,
                onToggleShowTemp = onToggleHudTemp
            )
        }

        // Interactive GPU Frame Stress Arena
        item {
            SectionHeader(title = strings.stressTestTitle)
        }
        item {
            TacticalCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    StressArenaCanvas(
                        running = uiState.isStressTestRunning,
                        loadLevel = uiState.stressLoadLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.background)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.loadLevel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(1 to "LOW", 2 to "HIGH", 3 to "EXTREME").forEach { (lvl, tag) ->
                            FilterChip(
                                selected = uiState.stressLoadLevel == lvl,
                                onClick = { onSetStressLoad(lvl) },
                                label = {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.cyanContainer,
                                    selectedLabelColor = colors.cyan
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onToggleStressTest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stress_test_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isStressTestRunning) colors.crimson else colors.cyan,
                            contentColor = if (uiState.isStressTestRunning) Color.White else MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(
                            imageVector = if (uiState.isStressTestRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isStressTestRunning) strings.stopStressTest else strings.startStressTest,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Network Ping & Jitter Analyzer
        item {
            SectionHeader(title = strings.pingTitle)
        }
        item {
            TacticalCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DEFAULT_PING_REGIONS.forEach { region ->
                            val selected = region.id == uiState.selectedPingRegion.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPingRegion(region) },
                                label = {
                                    Text(
                                        text = if (isKhmer) region.nameKm else region.nameEn,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emerald
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val pingQualityColor = when {
                        ping.samples.isEmpty() -> colors.muted
                        ping.packetLossPercent >= 50 || ping.avgMs >= 160 -> colors.crimson
                        ping.avgMs >= 95 -> colors.amber
                        ping.avgMs >= 45 -> colors.cyan
                        else -> colors.emerald
                    }
                    val pingQualityLabel = when {
                        ping.samples.isEmpty() -> "READY"
                        ping.packetLossPercent >= 50 || ping.avgMs >= 160 -> strings.pingHigh
                        ping.avgMs >= 95 -> strings.pingFair
                        ping.avgMs >= 45 -> strings.pingGood
                        else -> strings.pingExcellent
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (ping.avgMs > 0) "${ping.avgMs}" else "—",
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                                color = pingQualityColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ms",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        StatusBadge(text = pingQualityLabel, color = pingQualityColor)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Latency bar chart
                    PingBarChart(
                        samples = ping.samples.map { if (it.success) it.latencyMs else -1L },
                        barColor = pingQualityColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HudStat(strings.avgPing, if (ping.avgMs > 0) "${ping.avgMs}ms" else "—", pingQualityColor)
                        HudStat(strings.jitterLabel, if (ping.samples.size >= 2) "${ping.jitterMs}ms" else "—", colors.cyan)
                        HudStat(strings.lossLabel, "${ping.packetLossPercent}%", if (ping.packetLossPercent > 0) colors.crimson else colors.emerald)
                        HudStat(strings.minMaxLabel, if (ping.minMs > 0) "${ping.minMs}/${ping.maxMs}" else "—", MaterialTheme.colorScheme.onSurface)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onRunPingTest,
                        enabled = !ping.isTesting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_ping_test_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.emerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (ping.isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (ping.samples.isEmpty()) Icons.Rounded.NetworkPing else Icons.Rounded.Refresh,
                                contentDescription = null
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (ping.isTesting) strings.testingPing else strings.testPing,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun StressArenaCanvas(
    running: Boolean,
    loadLevel: Int,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(running, loadLevel) {
        if (!running) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase += dt * (1.2f + loadLevel * 0.65f)
                }
                lastNs = ns
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = size.minDimension

            // Cyber grid background
            val gridStep = 28.dp.toPx()
            var gx = 0f
            while (gx < size.width) {
                drawLine(colors.border.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(colors.border.copy(alpha = 0.25f), Offset(0f, gy), Offset(size.width, gy), 1f)
                gy += gridStep
            }

            // Concentric rotating hexagons
            val ringCount = when (loadLevel) {
                1 -> 4
                2 -> 7
                else -> 11
            }
            for (rIdx in 1..ringCount) {
                val radius = (minDim * 0.075f) * rIdx + sin(phase * 1.6f + rIdx * 0.5f) * 4f
                val angleOffset = phase * (if (rIdx % 2 == 0) 1f else -1f) * 0.6f + rIdx * 0.2f
                val path = Path()
                for (side in 0 until 6) {
                    val ang = angleOffset + (side * PI / 3.0).toFloat()
                    val px = cx + cos(ang) * radius
                    val py = cy + sin(ang) * radius
                    if (side == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                val strokeColor = if (rIdx % 2 == 0) colors.cyan else colors.emerald
                drawPath(
                    path = path,
                    color = strokeColor.copy(alpha = 0.35f + 0.45f * (rIdx.toFloat() / ringCount)),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Orbital particles
            val particleCount = when (loadLevel) {
                1 -> 24
                2 -> 64
                else -> 120
            }
            for (i in 0 until particleCount) {
                val frac = i.toFloat() / particleCount
                val orbitR = minDim * (0.14f + 0.34f * ((i % 7) / 6f))
                val speed = 0.7f + (i % 5) * 0.28f
                val angle = frac * 2f * PI.toFloat() + phase * speed
                val x = cx + cos(angle) * orbitR * 1.35f
                val y = cy + sin(angle) * orbitR
                val particleColor = if (i % 3 == 0) colors.emerald else colors.cyan
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(particleColor, Color.Transparent),
                        center = Offset(x, y),
                        radius = 8.dp.toPx()
                    ),
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 1.8.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        if (!running) {
            StatusBadge(
                text = "IDLE • TAP START TEST",
                color = colors.cyan
            )
        }
    }
}

@Composable
private fun PingBarChart(
    samples: List<Long>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    Canvas(modifier = modifier) {
        val totalSlots = 8
        val gap = 8.dp.toPx()
        val barWidth = (size.width - gap * (totalSlots - 1)) / totalSlots
        val maxVal = (samples.filter { it > 0 }.maxOrNull() ?: 120L).coerceAtLeast(80L).toFloat()

        for (i in 0 until totalSlots) {
            val x = i * (barWidth + gap)
            // Track bar
            drawRoundRect(
                color = colors.border.copy(alpha = 0.35f),
                topLeft = Offset(x, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            val valMs = samples.getOrNull(i) ?: continue
            if (valMs < 0L) {
                // Lost packet indicator
                drawRoundRect(
                    color = colors.crimson,
                    topLeft = Offset(x, size.height - 8.dp.toPx()),
                    size = Size(barWidth, 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            } else {
                val frac = (valMs / maxVal).coerceIn(0.14f, 1f)
                val h = size.height * frac
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
    }
}
