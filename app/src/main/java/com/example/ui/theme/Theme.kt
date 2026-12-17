package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette

private val GorillaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GorillaTVTheme(
    accentPalette: AccentPalette = AccentPalette.AMBER,
    content: @Composable () -> Unit,
) {
    val animatedPrimary by animateColorAsState(
        targetValue = accentPalette.primary,
        animationSpec = tween(350),
        label = "primaryAccent",
    )
    val animatedContainer by animateColorAsState(
        targetValue = accentPalette.container,
        animationSpec = tween(350),
        label = "containerAccent",
    )
    val animatedBright by animateColorAsState(
        targetValue = accentPalette.bright,
        animationSpec = tween(350),
        label = "brightAccent",
    )

    val colorScheme = darkColorScheme(
        primary = animatedPrimary,
        onPrimary = OnAmber,
        primaryContainer = animatedContainer,
        onPrimaryContainer = animatedBright,
        secondary = TealSecondary,
        onSecondary = ObsidianBg,
        secondaryContainer = TealContainer,
        onSecondaryContainer = TextPrimary,
        tertiary = LiveGreen,
        onTertiary = ObsidianBg,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceVariant,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceVariant,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = ObsidianSurfaceHigh,
        outline = ObsidianBorder,
        outlineVariant = ObsidianBorder.copy(alpha = 0.6f),
        error = ErrorRed,
        onError = ObsidianBg,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GorillaShapes,
        content = content,
    )
}
