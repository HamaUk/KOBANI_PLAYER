package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeType {
    DEFAULT_DARK,
    BLUE_OCEAN,
    PURPLE_NIGHT,
    GRADIENT_SUNSET
}

private val DefaultDarkScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceDarkElevated,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = OutlineDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    tertiary = FavIconBg,
    onTertiary = FavIconContent
)

private val BlueOceanScheme = darkColorScheme(
    primary = Color(0xFF2196F3),
    onPrimary = Color.White,
    background = Color(0xFF0A192F),
    surface = Color(0xFF112240),
    surfaceVariant = Color(0xFF1A365D),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFF8892B0),
    secondary = Color(0xFF64FFDA),
    onSecondary = Color.Black
)

private val PurpleNightScheme = darkColorScheme(
    primary = Color(0xFF9C27B0),
    onPrimary = Color.White,
    background = Color(0xFF120024),
    surface = Color(0xFF2A004F),
    surfaceVariant = Color(0xFF3F0071),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFD8B4E2),
    secondary = Color(0xFFFF4081),
    onSecondary = Color.White
)

private val GradientSunsetScheme = darkColorScheme(
    primary = Color(0xFFFF5722),
    onPrimary = Color.White,
    background = Color(0xFF2D1305),
    surface = Color(0xFF4A1A05),
    surfaceVariant = Color(0xFF6D2409),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFFFCCBC),
    secondary = Color(0xFFFFC107),
    onSecondary = Color.Black
)

@Composable
fun MyApplicationTheme(
    themeType: ThemeType = ThemeType.DEFAULT_DARK,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeType) {
        ThemeType.DEFAULT_DARK -> DefaultDarkScheme
        ThemeType.BLUE_OCEAN -> BlueOceanScheme
        ThemeType.PURPLE_NIGHT -> PurpleNightScheme
        ThemeType.GRADIENT_SUNSET -> GradientSunsetScheme
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
