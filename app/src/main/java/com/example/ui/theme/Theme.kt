package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val NewsprintLightColorScheme = lightColorScheme(
    primary = BroadcastRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E5),
    onPrimaryContainer = BroadcastRedPressed,
    secondary = EditorialNavy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE6F7),
    onSecondaryContainer = EditorialNavy,
    tertiary = ElectricCyanDark,
    onTertiary = Color.White,
    background = NewsprintBackground,
    onBackground = NewsprintInk,
    surface = NewsprintSurface,
    onSurface = NewsprintInk,
    surfaceVariant = NewsprintSurfaceVariant,
    onSurfaceVariant = NewsprintMuted,
    outline = NewsprintOutline,
    outlineVariant = Color(0xFFE4E8F0)
)

private val NightBroadcastDarkColorScheme = darkColorScheme(
    primary = BroadcastCrimsonDark,
    onPrimary = Color.White,
    primaryContainer = BroadcastCrimsonContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = ElectricCyan,
    onSecondary = Color(0xFF002438),
    secondaryContainer = Color(0xFF15344E),
    onSecondaryContainer = Color(0xFFCDEEFF),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1C00),
    background = ObsidianBackground,
    onBackground = ChalkInk,
    surface = ObsidianSurface,
    onSurface = ChalkInk,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateMuted,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E2636)
)

private val HighContrastDarkColorScheme = NightBroadcastDarkColorScheme.copy(
    background = Color.Black,
    surface = Color(0xFF090B10),
    surfaceVariant = Color(0xFF141923),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFD1D9E6),
    outline = Color(0xFF5A6882)
)

private val HighContrastLightColorScheme = NewsprintLightColorScheme.copy(
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFF0F2F6),
    onBackground = Color.Black,
    onSurface = Color.Black,
    onSurfaceVariant = Color(0xFF222831),
    outline = Color(0xFF6B7280)
)

val AIWireShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun AIWireTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    highContrast: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        isDark && highContrast -> HighContrastDarkColorScheme
        isDark -> NightBroadcastDarkColorScheme
        highContrast -> HighContrastLightColorScheme
        else -> NewsprintLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAIWireTypography(fontScale),
        shapes = AIWireShapes,
        content = content
    )
}
