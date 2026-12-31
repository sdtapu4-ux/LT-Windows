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

enum class AccentPreset(
    val label: String,
    val darkPrimary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
) {
    BLUE("Fluent Blue", Color(0xFF60CDFF), Color(0xFF0D3E63), Color(0xFF0067C0), Color(0xFFD5E9FF)),
    EMERALD("Emerald", Color(0xFF4CE0A8), Color(0xFF0B4935), Color(0xFF0F7A55), Color(0xFFCEF5E5)),
    VIOLET("Violet", Color(0xFFB39DFF), Color(0xFF332169), Color(0xFF6547C8), Color(0xFFE7DFFF)),
    CORAL("Coral", Color(0xFFFF9872), Color(0xFF5D2614), Color(0xFFD14B1A), Color(0xFFFFE1D6)),
    AMBER("Amber", Color(0xFFFFD056), Color(0xFF533C00), Color(0xFFB87D00), Color(0xFFFFEFC2)),
    ROSE("Rose", Color(0xFFFF8DB8), Color(0xFF5C1834), Color(0xFFC23069), Color(0xFFFFDDE9)),
}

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
    accentPreset: AccentPreset = AccentPreset.BLUE,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color(0xFF002336),
            primaryContainer = accentPreset.darkContainer,
            onPrimaryContainer = Color(0xFFEAF6FF),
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
    } else {
        lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.lightContainer,
            onPrimaryContainer = Color(0xFF001C30),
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
    }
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
