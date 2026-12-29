package com.rupeeledger.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val KharchaLightColorScheme = lightColorScheme(
    primary = KharchaColors.Primary,
    onPrimary = KharchaColors.Surface,
    primaryContainer = KharchaColors.Accent,
    onPrimaryContainer = KharchaColors.Ink,
    secondary = KharchaColors.Info,
    onSecondary = KharchaColors.Surface,
    background = KharchaColors.Bg,
    onBackground = KharchaColors.Ink,
    surface = KharchaColors.Surface,
    onSurface = KharchaColors.Ink,
    surfaceVariant = KharchaColors.SegmentTrack,
    onSurfaceVariant = KharchaColors.TextMuted,
    outline = KharchaColors.Border,
    outlineVariant = KharchaColors.Divider,
    error = KharchaColors.DangerBar,
    onError = KharchaColors.Surface
)

@Composable
fun KharchaTheme(
    darkStatusBar: Boolean = false,
    statusBarColor: Color = if (darkStatusBar) KharchaColors.Primary else KharchaColors.Bg,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = statusBarColor.toArgb()
            window.navigationBarColor = if (darkStatusBar) {
                KharchaColors.Primary.toArgb()
            } else {
                KharchaColors.Surface.toArgb()
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkStatusBar
            controller.isAppearanceLightNavigationBars = !darkStatusBar
        }
    }

    MaterialTheme(
        colorScheme = KharchaLightColorScheme,
        typography = KharchaTypography,
        content = content
    )
}
