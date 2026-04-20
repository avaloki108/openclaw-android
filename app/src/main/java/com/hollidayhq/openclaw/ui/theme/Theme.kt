package com.hollidayhq.openclaw.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// OpenClaw colors
val ClawTeal = Color(0xFF00BFA5)
val ClawTealDark = Color(0xFF00897B)
val ClawTealLight = Color(0xFF64FFDA)
val ClawOrange = Color(0xFFFF6D00)
val ClawRed = Color(0xFFD32F2F)
val ClawBgDark = Color(0xFF0D1117)
val ClawBgCard = Color(0xFF161B22)
val ClawBgCardHover = Color(0xFF1C2333)
val ClawTextPrimary = Color(0xFFE6EDF3)
val ClawTextSecondary = Color(0xFF8B949E)
val ClawBorder = Color(0xFF30363D)

private val DarkColorScheme = darkColorScheme(
    primary = ClawTeal,
    onPrimary = Color.Black,
    primaryContainer = ClawTealDark,
    onPrimaryContainer = ClawTealLight,
    secondary = ClawOrange,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4A2800),
    onSecondaryContainer = Color(0xFFFFDDB3),
    tertiary = ClawTealLight,
    background = ClawBgDark,
    onBackground = ClawTextPrimary,
    surface = ClawBgCard,
    onSurface = ClawTextPrimary,
    surfaceVariant = ClawBgCardHover,
    onSurfaceVariant = ClawTextSecondary,
    outline = ClawBorder,
    error = ClawRed,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = ClawTealDark,
    onPrimary = Color.White,
    primaryContainer = ClawTealLight,
    onPrimaryContainer = Color(0xFF00201C),
    secondary = ClawOrange,
    onSecondary = Color.White,
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF1F2328),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2328),
)

@Composable
fun OpenClawTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
