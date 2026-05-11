package com.example.mycarstats.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppTheme {
    CYBER_OCEAN,
    STEALTH_MODE,
    TRACK_MODE
}

private val CyberColorScheme = darkColorScheme(
    primary = CyberCyan,
    secondary = CyberNeonBlue,
    tertiary = CyberTeal,
    background = CyberMidnight,
    surface = Color(0xFF151B2B),
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = CyberCyan,
    onSurface = Color.White
)

private val StealthColorScheme = darkColorScheme(
    primary = StealthAmber,
    secondary = StealthRed,
    tertiary = Color.DarkGray,
    background = StealthBlack,
    surface = StealthGrey,
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = StealthAmber,
    onSurface = Color.White
)

private val TrackColorScheme = lightColorScheme(
    primary = TrackHighVisRed,
    secondary = TrackBlack,
    tertiary = Color.Gray,
    background = TrackWhite,
    surface = TrackSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.Black,
    onBackground = TrackBlack,
    onSurface = TrackBlack
)

@Composable
fun MyCarStatsTheme(
    appTheme: AppTheme = AppTheme.CYBER_OCEAN,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.CYBER_OCEAN -> CyberColorScheme
        AppTheme.STEALTH_MODE -> StealthColorScheme
        AppTheme.TRACK_MODE -> TrackColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val isLight = appTheme == AppTheme.TRACK_MODE
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
