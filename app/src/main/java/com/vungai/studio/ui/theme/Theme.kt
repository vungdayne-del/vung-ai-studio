package com.vungai.studio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object VungColors {
    val Background = Color(0xFF0B0B0D)
    val Surface = Color(0xFF161618)
    val SurfaceHigh = Color(0xFF1F1F22)
    val Border = Color(0xFF2A2A2E)
    val OnSurface = Color(0xFFF2F2F2)
    val Muted = Color(0xFF9A9AA0)
    val Accent = Color(0xFFF2F2F2)
    val OnAccent = Color(0xFF0B0B0D)
}

private val Scheme = darkColorScheme(
    primary = VungColors.Accent,
    onPrimary = VungColors.OnAccent,
    background = VungColors.Background,
    onBackground = VungColors.OnSurface,
    surface = VungColors.Surface,
    onSurface = VungColors.OnSurface,
    surfaceVariant = VungColors.SurfaceHigh,
    onSurfaceVariant = VungColors.Muted,
    outline = VungColors.Border,
)

/** Luôn dùng giao diện tối theo yêu cầu thiết kế. */
@Composable
fun VungTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_VARIABLE")
    val system = isSystemInDarkTheme()
    MaterialTheme(colorScheme = Scheme, content = content)
}
