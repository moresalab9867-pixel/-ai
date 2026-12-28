package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemePreset

private fun buildLightScheme(preset: ThemePreset): ColorScheme {
    val (primary, secondary, container) = when (preset) {
        ThemePreset.EMERALD -> Triple(EmeraldPrimary, GoldAntique, EmeraldSoft)
        ThemePreset.MIDNIGHT -> Triple(MidnightPrimary, MidnightSecondary, MidnightContainer)
        ThemePreset.SAPPHIRE -> Triple(SapphirePrimary, SapphireSecondary, SapphireContainer)
        ThemePreset.AMBER -> Triple(AmberPrimary, AmberSecondary, AmberContainer)
        ThemePreset.ROSE -> Triple(RosePrimary, RoseSecondary, RoseContainer)
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = InkPrimary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = GoldLight,
        onSecondaryContainer = GoldDark,
        background = IvoryBg,
        onBackground = InkPrimary,
        surface = IvorySurface,
        onSurface = InkPrimary,
        surfaceVariant = IvorySurfaceVariant,
        onSurfaceVariant = InkSecondary,
        outline = OutlineLight,
        error = ErrorCoral,
        onError = Color.White,
    )
}

private fun buildDarkScheme(preset: ThemePreset): ColorScheme {
    val (primary, secondary, container) = when (preset) {
        ThemePreset.EMERALD -> Triple(Color(0xFF4FB88E), GoldAntique, EmeraldDarkContainer)
        ThemePreset.MIDNIGHT -> Triple(Color(0xFF8AA8D4), MidnightSecondary, Color(0xFF1F2A3A))
        ThemePreset.SAPPHIRE -> Triple(Color(0xFF7CB4ED), SapphireSecondary, Color(0xFF16324E))
        ThemePreset.AMBER -> Triple(Color(0xFFEDB167), Color(0xFF5FB896), Color(0xFF3E2912))
        ThemePreset.ROSE -> Triple(Color(0xFFE789A5), RoseSecondary, Color(0xFF3D1926))
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF062118),
        primaryContainer = container,
        onPrimaryContainer = NightInk,
        secondary = secondary,
        onSecondary = Color(0xFF1E1706),
        secondaryContainer = Color(0xFF3A3016),
        onSecondaryContainer = GoldLight,
        background = NightBg,
        onBackground = NightInk,
        surface = NightSurface,
        onSurface = NightInk,
        surfaceVariant = NightSurfaceVariant,
        onSurfaceVariant = NightInkSecondary,
        outline = OutlineDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AiIslamTheme(
    themePreset: ThemePreset = ThemePreset.EMERALD,
    darkTheme: Boolean = isSystemInDarkTheme(),
    isRtl: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) buildDarkScheme(themePreset) else buildLightScheme(themePreset)
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isRtl = isRtl, fontScale = fontScale),
            shapes = AppShapes,
            content = content,
        )
    }
}
