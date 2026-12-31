package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = FluentBlueDarkPrimary,
    onPrimary = FluentBlueDarkOnPrimary,
    primaryContainer = FluentBlueDarkContainer,
    onPrimaryContainer = FluentBlueDarkOnContainer,
    secondary = FluentTeal,
    onSecondary = Color(0xFF00272B),
    background = FluentSlateDarkBackground,
    onBackground = FluentDarkOnSurface,
    surface = FluentSlateDarkSurface,
    onSurface = FluentDarkOnSurface,
    surfaceVariant = FluentSlateDarkSurfaceVariant,
    onSurfaceVariant = FluentDarkOnSurfaceMuted,
    outline = FluentDarkOutline,
    error = FluentDanger,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = FluentBlueLightPrimary,
    onPrimary = FluentBlueLightOnPrimary,
    primaryContainer = FluentBlueLightContainer,
    onPrimaryContainer = FluentBlueLightOnContainer,
    secondary = FluentTeal,
    onSecondary = Color.White,
    background = FluentMicaLightBackground,
    onBackground = FluentLightOnSurface,
    surface = FluentMicaLightSurface,
    onSurface = FluentLightOnSurface,
    surfaceVariant = FluentMicaLightSurfaceVariant,
    onSurfaceVariant = FluentLightOnSurfaceMuted,
    outline = FluentLightOutline,
    error = FluentDanger,
    onError = Color.White,
)

@Immutable
data class FluentAcrylicColors(
    val isDark: Boolean,
    val panelBackground: Color,
    val taskbarBackground: Color,
    val cardBackground: Color,
    val panelBorder: Color,
    val subtleHover: Color,
    val titleBarBackground: Color,
    val desktopText: Color,
    val desktopTextShadow: Color,
)

val DarkAcrylicColors = FluentAcrylicColors(
    isDark = true,
    panelBackground = FluentDarkAcrylic,
    taskbarBackground = FluentDarkTaskbar,
    cardBackground = FluentDarkCard,
    panelBorder = Color(0x2EFFFFFF),
    subtleHover = Color(0x1EFFFFFF),
    titleBarBackground = Color(0xF01C2536),
    desktopText = Color.White,
    desktopTextShadow = Color(0xC8000000),
)

val LightAcrylicColors = FluentAcrylicColors(
    isDark = false,
    panelBackground = FluentLightAcrylic,
    taskbarBackground = FluentLightTaskbar,
    cardBackground = FluentLightCard,
    panelBorder = Color(0x220D1B2A),
    subtleHover = Color(0x140D1B2A),
    titleBarBackground = Color(0xF2EBF2FA),
    desktopText = Color.White,
    desktopTextShadow = Color(0xB8000000),
)

val LocalAcrylicColors = staticCompositionLocalOf { DarkAcrylicColors }

val FluentShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val acrylicColors = if (darkTheme) DarkAcrylicColors else LightAcrylicColors

    CompositionLocalProvider(LocalAcrylicColors provides acrylicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = FluentShapes,
            content = content,
        )
    }
}
