package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DeviceTelemetry
import com.example.data.model.FpsSnapshot
import com.example.data.model.OverlayHudStyle
import com.example.data.model.UserPreferences
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import kotlin.math.roundToInt

/**
 * Draggable in-app FPS On Display floating pill.
 * Zero permissions required; works across every tab inside PulseFPS.
 */
@Composable
fun FloatingFpsOverlayPill(
    fpsSnapshot: FpsSnapshot,
    telemetry: DeviceTelemetry,
    preferences: UserPreferences,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onCycleStyle: () -> Unit,
    onPopOutGlobal: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val initialX = with(density) { 16.dp.toPx() }
    val initialY = with(density) { 64.dp.toPx() }
    val bottomSafePx = with(density) { 96.dp.toPx() }

    var offsetX by remember { mutableFloatStateOf(initialX) }
    var offsetY by remember { mutableFloatStateOf(initialY) }
    var pillSize by remember { mutableStateOf(IntSize.Zero) }

    val clampedX = offsetX.coerceIn(
        0f,
        (containerWidthPx - pillSize.width).coerceAtLeast(0f)
    )
    val clampedY = offsetY.coerceIn(
        0f,
        (containerHeightPx - pillSize.height - bottomSafePx).coerceAtLeast(0f)
    )

    Box(
        modifier = modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .onSizeChanged { pillSize = it }
            .pointerInput(containerWidthPx, containerHeightPx, pillSize) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(
                        0f,
                        (containerWidthPx - pillSize.width).coerceAtLeast(0f)
                    )
                    offsetY = (offsetY + dragAmount.y).coerceIn(
                        0f,
                        (containerHeightPx - pillSize.height - bottomSafePx).coerceAtLeast(0f)
                    )
                }
            }
            .testTag("floating_fps_hud")
    ) {
        FpsHudPillVisual(
            fpsSnapshot = fpsSnapshot,
            telemetry = telemetry,
            style = preferences.fpsOverlayStyle,
            opacity = preferences.fpsOverlayOpacity,
            scale = preferences.fpsOverlayScale,
            showRam = preferences.fpsOverlayShowRam,
            showTemp = preferences.fpsOverlayShowTemp,
            onTapCycle = onCycleStyle,
            onPopOut = onPopOutGlobal,
            onClose = onDismiss
        )
    }
}

@Composable
fun FpsHudPillVisual(
    fpsSnapshot: FpsSnapshot,
    telemetry: DeviceTelemetry,
    style: OverlayHudStyle,
    opacity: Float,
    scale: Float,
    showRam: Boolean,
    showTemp: Boolean,
    modifier: Modifier = Modifier,
    onTapCycle: (() -> Unit)? = null,
    onPopOut: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    val colors = PulseTheme.colors
    val targetHz = telemetry.currentRefreshRateHz.coerceAtLeast(30f)
    val fpsVal = fpsSnapshot.currentFps
    val fpsColor = when {
        fpsVal <= 0f -> colors.cyan
        fpsVal >= targetHz * 0.85f -> colors.emerald
        fpsVal >= targetHz * 0.6f -> colors.amber
        else -> colors.crimson
    }
    val fpsText = if (fpsVal > 0f) "${fpsVal.roundToInt()} FPS" else "${targetHz.roundToInt()} Hz"

    val details = buildList {
        when (style) {
            OverlayHudStyle.COMPACT -> Unit
            OverlayHudStyle.STANDARD -> {
                if (fpsSnapshot.frameTimeMs > 0f) add("${"%.0f".format(fpsSnapshot.frameTimeMs)}ms")
                add("${targetHz.roundToInt()}Hz")
            }
            OverlayHudStyle.PRO -> {
                add("${targetHz.roundToInt()}Hz")
                if (showRam) add("RAM ${telemetry.ramUsagePercent}%")
                if (showTemp && telemetry.batteryTempCelsius > 0f) {
                    add("${"%.0f".format(telemetry.batteryTempCelsius)}°C")
                }
            }
        }
    }

    val containerModifier = if (onTapCycle != null) {
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onTapCycle)
    } else {
        modifier.clip(RoundedCornerShape(16.dp))
    }

    Surface(
        modifier = containerModifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = opacity.coerceIn(0.4f, 1f)),
        border = BorderStroke(1.dp, fpsColor.copy(alpha = 0.55f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(
                start = (10 * scale).dp,
                end = if (onClose != null) 4.dp else (10 * scale).dp,
                top = (6 * scale).dp,
                bottom = (6 * scale).dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size((7 * scale).dp)
                    .clip(CircleShape)
                    .background(fpsColor)
            )
            Text(
                text = fpsText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (12.5f * scale).sp
                ),
                color = fpsColor,
                maxLines = 1
            )
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = (10.5f * scale).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onPopOut != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPopOut)
                        .testTag("pop_out_fps_hud_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Show everywhere outside app",
                        tint = colors.cyan,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (onClose != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("close_floating_fps_hud"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hide FPS HUD",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FpsOnDisplayControlCard(
    fpsSnapshot: FpsSnapshot,
    telemetry: DeviceTelemetry,
    preferences: UserPreferences,
    isSystemOverlayRunning: Boolean,
    hasOverlayPermission: Boolean,
    isIgnoringBatteryOpt: Boolean,
    strings: AppStrings,
    onToggleInApp: (Boolean) -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenBatteryOpt: () -> Unit,
    onSelectStyle: (OverlayHudStyle) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onToggleShowRam: (Boolean) -> Unit,
    onToggleShowTemp: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val isKhmer = preferences.language == AppLanguage.KHMER

    TacticalCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        borderColor = if (isSystemOverlayRunning || preferences.fpsOverlayInApp) {
            colors.emerald.copy(alpha = 0.45f)
        } else {
            colors.border
        }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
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
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.fpsOnDisplayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.fpsOnDisplaySub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isSystemOverlayRunning) {
                    StatusBadge(text = "LIVE", color = colors.emerald)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                FpsHudPillVisual(
                    fpsSnapshot = fpsSnapshot,
                    telemetry = telemetry,
                    style = preferences.fpsOverlayStyle,
                    opacity = preferences.fpsOverlayOpacity,
                    scale = preferences.fpsOverlayScale,
                    showRam = preferences.fpsOverlayShowRam,
                    showTemp = preferences.fpsOverlayShowTemp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Toggle 1: In-App Floating HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.inAppHudTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.inAppHudSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = preferences.fpsOverlayInApp,
                    onCheckedChange = onToggleInApp,
                    modifier = Modifier.testTag("switch_in_app_fps_hud"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = colors.emerald
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = colors.divider
            )

            // Toggle 2: Over-Games System Overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.overAppsHudTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isSystemOverlayRunning) strings.overAppsHudSubOn else strings.overAppsHudSubOff,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSystemOverlayRunning) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isSystemOverlayRunning,
                    onCheckedChange = { onToggleSystemOverlay() },
                    modifier = Modifier.testTag("switch_over_games_fps_hud"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = colors.emerald
                    )
                )
            }

            if (!hasOverlayPermission && !isSystemOverlayRunning) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onToggleSystemOverlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_overlay_permission_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cyanContainer,
                        contentColor = colors.cyan
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.grantOverlayPermission,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (hasOverlayPermission && !isIgnoringBatteryOpt) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenBatteryOpt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("battery_unrestrict_overlay_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.amberContainer,
                        contentColor = colors.amber
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.allowBackgroundBattery,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // HUD Style Chips
            Text(
                text = strings.hudStyleLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayHudStyle.entries.forEach { style ->
                    FilterChip(
                        selected = preferences.fpsOverlayStyle == style,
                        onClick = { onSelectStyle(style) },
                        label = {
                            Text(
                                text = if (isKhmer) style.labelKm else style.labelEn,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emerald
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_style_${style.id}")
                    )
                }
            }

            if (preferences.fpsOverlayStyle == OverlayHudStyle.PRO) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.fpsOverlayShowRam,
                        onClick = { onToggleShowRam(!preferences.fpsOverlayShowRam) },
                        label = { Text(strings.hudShowRam) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyan
                        )
                    )
                    FilterChip(
                        selected = preferences.fpsOverlayShowTemp,
                        onClick = { onToggleShowTemp(!preferences.fpsOverlayShowTemp) },
                        label = { Text(strings.hudShowTemp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cyanContainer,
                            selectedLabelColor = colors.cyan
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Opacity Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.hudOpacityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(preferences.fpsOverlayOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.emerald
                )
            }
            Slider(
                value = preferences.fpsOverlayOpacity,
                onValueChange = onOpacityChange,
                valueRange = 0.45f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.emerald,
                    activeTrackColor = colors.emerald
                ),
                modifier = Modifier.testTag("slider_hud_opacity")
            )

            // Scale Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.hudScaleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(preferences.fpsOverlayScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.cyan
                )
            }
            Slider(
                value = preferences.fpsOverlayScale,
                onValueChange = onScaleChange,
                valueRange = 0.85f..1.25f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.cyan,
                    activeTrackColor = colors.cyan
                ),
                modifier = Modifier.testTag("slider_hud_scale")
            )

            Text(
                text = strings.hudHonestNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OverlayPermissionDialog(
    strings: AppStrings,
    onConfirmOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PulseTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = null,
                tint = colors.emerald
            )
        },
        title = { Text(strings.overlayPermDialogTitle) },
        text = { Text(strings.overlayPermDialogBody) },
        confirmButton = {
            Button(
                onClick = onConfirmOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(strings.openSettingsBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
