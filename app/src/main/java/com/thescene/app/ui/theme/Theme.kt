package com.thescene.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

private val LightColors = lightColorScheme(
    primary = Color(0xFFE8364A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDADC),
    onPrimaryContainer = Color(0xFF40000D),
    secondary = Color(0xFFE07A00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3C2),
    onSecondaryContainer = Color(0xFF2C1600),
    tertiary = Color(0xFF6750A4),
    background = Color(0xFFFFFBFA),
    surface = Color(0xFFFFFBFA),
    surfaceVariant = Color(0xFFF5E9E9),
    surfaceContainerLow = Color(0xFFFDF1F1),
    surfaceContainer = Color(0xFFF8ECEC),
    surfaceContainerHigh = Color(0xFFF3E6E6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7A86),
    onPrimary = Color(0xFF67001A),
    primaryContainer = Color(0xFF8F0A2A),
    onPrimaryContainer = Color(0xFFFFDADC),
    secondary = Color(0xFFFFB868),
    onSecondary = Color(0xFF482900),
    secondaryContainer = Color(0xFF673D00),
    onSecondaryContainer = Color(0xFFFFE3C2),
    tertiary = Color(0xFFCFBCFF),
    background = Color(0xFF151112),
    surface = Color(0xFF151112),
    surfaceVariant = Color(0xFF2B2526),
    surfaceContainerLow = Color(0xFF1D1819),
    surfaceContainer = Color(0xFF221C1D),
    surfaceContainerHigh = Color(0xFF2C2627),
)

private val Base = Typography()
private val SceneTypography = Base.copy(
    displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.Black),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun SceneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = SceneTypography,
        content = content,
    )
}
