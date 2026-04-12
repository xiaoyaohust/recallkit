package com.recallkit.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B5F),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFB66D3C),
    background = Color(0xFFF6F2E8),
    onBackground = Color(0xFF1E2724),
    surface = Color(0xFFFFFCF8),
    onSurface = Color(0xFF1E2724),
    surfaceVariant = Color(0xFFF0E9DD),
    outline = Color(0xFFDDD2C0),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FB09F),
    secondary = Color(0xFFDB9D72),
    background = Color(0xFF141816),
    surface = Color(0xFF1B211E),
    surfaceVariant = Color(0xFF24302C),
)

private val RecallKitTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
    ),
)

object RecallKitThemeTokens {
    val ScreenPadding = 20.dp
    val SectionSpacing = 20.dp
    val CardPadding = 20.dp
    val CornerLarge = 24.dp
    val CornerMedium = 18.dp
}

@Composable
fun RecallKitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors: ColorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = RecallKitTypography,
        content = content,
    )
}
