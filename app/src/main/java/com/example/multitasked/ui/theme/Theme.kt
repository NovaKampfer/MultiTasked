package com.example.multitasked.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// AppTheme enum to define available themes
enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK,
    OCEAN,
    FOREST,
    SUNSET
}

/**
 * Extra brand colors Material's ColorScheme has no slot for:
 * the signature gradient, the background glows and muted text.
 */
@Immutable
data class BrandColors(
    val gradientStart: Color,
    val gradientEnd: Color,
    val glowA: Color,
    val glowB: Color,
    val textMuted: Color,
    val isDark: Boolean
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
}

val LocalBrand = staticCompositionLocalOf {
    BrandColors(Violet, Cyan, Violet, Cyan, MidnightTextMuted, isDark = true)
}

object Brand {
    val colors: BrandColors
        @Composable @ReadOnlyComposable get() = LocalBrand.current
}

private data class Palette(val scheme: ColorScheme, val brand: BrandColors)

private fun darkPalette(
    background: Color, surface: Color, surfaceHigh: Color, outline: Color,
    text: Color, muted: Color,
    primary: Color, secondary: Color, onPrimary: Color = Color.White
) = Palette(
    scheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.22f).compositeOver(surface),
        onPrimaryContainer = text,
        secondary = secondary,
        onSecondary = Color.Black,
        secondaryContainer = secondary.copy(alpha = 0.18f).compositeOver(surface),
        onSecondaryContainer = text,
        tertiary = Pink,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = muted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHigh,
        outline = outline,
        outlineVariant = outline,
        error = Color(0xFFFF6B7D),
        onError = Color.White
    ),
    brand = BrandColors(primary, secondary, primary, secondary, muted, isDark = true)
)

private val MidnightPalette = darkPalette(
    Midnight, MidnightSurface, MidnightSurfaceHigh, MidnightOutline,
    MidnightText, MidnightTextMuted, primary = Violet, secondary = Cyan
)

private val DaylightPalette = Palette(
    scheme = lightColorScheme(
        primary = Violet,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE9E4FF),
        onPrimaryContainer = Color(0xFF2A1A7A),
        secondary = Color(0xFF0891B2),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD5F6FC),
        onSecondaryContainer = Color(0xFF083344),
        tertiary = Pink,
        background = Daylight,
        onBackground = DaylightText,
        surface = DaylightSurface,
        onSurface = DaylightText,
        surfaceVariant = DaylightSurfaceHigh,
        onSurfaceVariant = DaylightTextMuted,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = DaylightSurface,
        surfaceContainer = DaylightSurface,
        surfaceContainerHigh = DaylightSurfaceHigh,
        surfaceContainerHighest = DaylightSurfaceHigh,
        outline = DaylightOutline,
        outlineVariant = DaylightOutline,
        error = Color(0xFFE5484D)
    ),
    brand = BrandColors(Violet, Cyan, VioletSoft, Cyan, DaylightTextMuted, isDark = false)
)

private val OceanPalette = darkPalette(
    OceanBackground, OceanSurface, OceanSurfaceHigh, OceanOutline,
    OceanText, OceanTextMuted, primary = Sky, secondary = Color(0xFF2DD4BF), onPrimary = Color(0xFF04131F)
)

private val ForestPalette = darkPalette(
    ForestBackground, ForestSurface, ForestSurfaceHigh, ForestOutline,
    ForestText, ForestTextMuted, primary = ForestGreen, secondary = ForestLime, onPrimary = Color(0xFF07140E)
)

private val SunsetPalette = darkPalette(
    SunsetBackground, SunsetSurface, SunsetSurfaceHigh, SunsetOutline,
    SunsetText, SunsetTextMuted, primary = Coral, secondary = Pink
).let { it.copy(brand = it.brand.copy(gradientEnd = SunsetGold, glowB = SunsetGold)) }

/** Gradient pair used to preview a theme in Settings. */
fun AppTheme.previewGradient(): List<Color> = when (this) {
    AppTheme.SYSTEM -> listOf(Daylight, Midnight)
    AppTheme.LIGHT -> listOf(VioletSoft, Color(0xFFD5F6FC))
    AppTheme.DARK -> listOf(Violet, Cyan)
    AppTheme.OCEAN -> listOf(Sky, Color(0xFF2DD4BF))
    AppTheme.FOREST -> listOf(ForestGreen, ForestLime)
    AppTheme.SUNSET -> listOf(Coral, SunsetGold)
}

@Composable
fun MultiTaskedTheme(
    theme: AppTheme,
    content: @Composable () -> Unit
) {
    val palette = when (theme) {
        AppTheme.SYSTEM -> if (isSystemInDarkTheme()) MidnightPalette else DaylightPalette
        AppTheme.LIGHT -> DaylightPalette
        AppTheme.DARK -> MidnightPalette
        AppTheme.OCEAN -> OceanPalette
        AppTheme.FOREST -> ForestPalette
        AppTheme.SUNSET -> SunsetPalette
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !palette.brand.isDark
                isAppearanceLightNavigationBars = !palette.brand.isDark
            }
        }
    }

    CompositionLocalProvider(LocalBrand provides palette.brand) {
        MaterialTheme(
            colorScheme = palette.scheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
