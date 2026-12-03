package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val NewsreaderFontFamily = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.SemiBold),
    Font(R.font.newsreader, FontWeight.Bold),
    Font(R.font.newsreader, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

fun buildAIWireTypography(fontScale: Float = 1.0f): Typography {
    val clampedScale = fontScale.coerceIn(0.85f, 1.4f)
    fun scaled(size: Float) = (size * clampedScale).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = scaled(30f),
            lineHeight = scaled(35f),
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(26f),
            lineHeight = scaled(31f),
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(22f),
            lineHeight = scaled(27f),
            letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(19f),
            lineHeight = scaled(24f)
        ),
        titleLarge = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(18f),
            lineHeight = scaled(24f)
        ),
        titleMedium = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(15.5f),
            lineHeight = scaled(21f)
        ),
        titleSmall = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(13.5f),
            lineHeight = scaled(18f)
        ),
        bodyLarge = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(16f),
            lineHeight = scaled(25f)
        ),
        bodyMedium = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(14f),
            lineHeight = scaled(20f)
        ),
        bodySmall = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(12.5f),
            lineHeight = scaled(17f)
        ),
        labelLarge = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(13f),
            lineHeight = scaled(16f),
            letterSpacing = 0.4.sp
        ),
        labelMedium = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(11f),
            lineHeight = scaled(14f),
            letterSpacing = 0.6.sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(10f),
            lineHeight = scaled(13f),
            letterSpacing = 0.5.sp
        )
    )
}
