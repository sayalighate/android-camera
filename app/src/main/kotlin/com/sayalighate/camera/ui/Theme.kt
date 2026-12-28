package com.sayalighate.camera.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFFFB300)
val RecRed = Color(0xFFFF3B30)
val Panel = Color(0xCC121212)
val Chip = Color(0xFF262626)

private val Scheme =
    darkColorScheme(
        primary = Amber,
        onPrimary = Color.Black,
        background = Color.Black,
        surface = Color(0xFF121212),
        onSurface = Color.White,
    )

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
