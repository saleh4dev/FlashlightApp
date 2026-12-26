package com.flashlight.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BackgroundDark = Color(0xFF0D0F14)
val SurfaceDark = Color(0xFF171B24)
val SurfaceElevated = Color(0xFF202633)
val TorchAmber = Color(0xFFFFC107)
val TorchAmberBright = Color(0xFFFFE082)
val TorchAmberDeep = Color(0xFFFF8F00)
val SosRed = Color(0xFFFF5252)
val TextPrimary = Color(0xFFF3F5F8)
val TextSecondary = Color(0xFF9AA3B5)
val BorderSubtle = Color(0xFF2B3242)

private val FlashlightColorScheme = darkColorScheme(
    primary = TorchAmber,
    onPrimary = Color(0xFF14110A),
    secondary = TorchAmberBright,
    onSecondary = Color(0xFF14110A),
    error = SosRed,
    onError = Color.White,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

@Composable
fun FlashlightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FlashlightColorScheme,
        content = content
    )
}
