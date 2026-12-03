package com.onecam.sapphiren.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val OneCamColors = darkColorScheme(
    primary = Color(0xFFFFD60A),
    onPrimary = Color.Black,
    secondary = Color(0xFF30D158),
    background = Color(0xFF000000),
    surface = Color(0xFF0B0B0F),
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun OneCamTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    MaterialTheme(
        colorScheme = OneCamColors,
        content = content,
    )
}
