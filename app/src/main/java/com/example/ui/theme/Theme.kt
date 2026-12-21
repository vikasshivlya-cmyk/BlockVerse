package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalVibeTheme = staticCompositionLocalOf { AllVibeThemes.first() }

private val BlockverseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BlockverseTheme(
    vibeTheme: VibeThemeSpec = AllVibeThemes.first(),
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveTheme = if (highContrast) {
        vibeTheme.copy(
            bgTop = Color(0xFF04060E),
            bgBottom = Color(0xFF090D1C),
            boardOuter = Color(0xFF000000),
            boardCellEmpty = Color(0xFF141826),
            boardCellEmptyAlt = Color(0xFF1B2033),
            boardBorder = Color(0xCCFFFFFF),
            onSurface = Color.White,
            onSurfaceMuted = Color(0xFFD6E0F5)
        )
    } else {
        vibeTheme
    }

    val colorScheme = darkColorScheme(
        primary = effectiveTheme.primary,
        onPrimary = Color(0xFF061024),
        secondary = effectiveTheme.secondary,
        onSecondary = Color.White,
        tertiary = effectiveTheme.accent,
        onTertiary = Color(0xFF1A1200),
        background = effectiveTheme.bgTop,
        onBackground = effectiveTheme.onSurface,
        surface = effectiveTheme.surface,
        onSurface = effectiveTheme.onSurface,
        surfaceVariant = effectiveTheme.surfaceElevated,
        onSurfaceVariant = effectiveTheme.onSurfaceMuted,
        outline = effectiveTheme.boardBorder
    )

    CompositionLocalProvider(LocalVibeTheme provides effectiveTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlockverseTypography,
            shapes = BlockverseShapes,
            content = content
        )
    }
}
