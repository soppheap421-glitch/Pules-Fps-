package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PulseExtendedColors(
    val border: Color = HairlineBorder,
    val divider: Color = SubtleDivider,
    val emerald: Color = TurboEmerald,
    val emeraldContainer: Color = TurboEmeraldContainer,
    val cyan: Color = TelemetryCyan,
    val cyanContainer: Color = TelemetryCyanContainer,
    val amber: Color = SignalAmber,
    val amberContainer: Color = SignalAmberContainer,
    val crimson: Color = ThermalCrimson,
    val crimsonContainer: Color = ThermalCrimsonContainer,
    val muted: Color = TextMuted
)

val LocalPulseColors = staticCompositionLocalOf { PulseExtendedColors() }

private val PulseDarkColorScheme = darkColorScheme(
    primary = TurboEmerald,
    onPrimary = Color(0xFF001F0F),
    primaryContainer = TurboEmeraldContainer,
    onPrimaryContainer = TurboEmerald,
    secondary = TelemetryCyan,
    onSecondary = Color(0xFF001F29),
    secondaryContainer = TelemetryCyanContainer,
    onSecondaryContainer = TelemetryCyan,
    tertiary = SignalAmber,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = SignalAmberContainer,
    onTertiaryContainer = SignalAmber,
    error = ThermalCrimson,
    onError = Color(0xFF33000B),
    errorContainer = ThermalCrimsonContainer,
    onErrorContainer = ThermalCrimson,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteElevated,
    surfaceContainerHigh = GraphiteHighest,
    surfaceContainerHighest = Color(0xFF283544),
    outline = HairlineBorder,
    outlineVariant = SubtleDivider
)

val PulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseFpsTheme(
    useKhmerFont: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalPulseColors provides PulseExtendedColors()) {
        MaterialTheme(
            colorScheme = PulseDarkColorScheme,
            typography = buildTypographyForKhmer(useKhmerFont),
            shapes = PulseShapes,
            content = content
        )
    }
}

object PulseTheme {
    val colors: PulseExtendedColors
        @Composable
        get() = LocalPulseColors.current
}
