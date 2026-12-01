package com.blackholelab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SpaceBlack = Color(0xFF07090E)
val DeepSurface = Color(0xFF111622)
val ElevatedSurface = Color(0xFF1A2233)
val GlassSurface = Color(0xD9101521)
val CyanAccent = Color(0xFF38D9F5)
val CyanContainer = Color(0xFF0E3A47)
val WarmAmber = Color(0xFFF5A623)
val SoftWhite = Color(0xFFEDF2F7)
val MutedSlate = Color(0xFF9AA8BC)
val SubtleBorder = Color(0x33FFFFFF)

private val BlackHoleColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = SpaceBlack,
    primaryContainer = CyanContainer,
    onPrimaryContainer = SoftWhite,
    secondary = WarmAmber,
    onSecondary = SpaceBlack,
    background = SpaceBlack,
    onBackground = SoftWhite,
    surface = DeepSurface,
    onSurface = SoftWhite,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = MutedSlate,
    outline = SubtleBorder
)

@Composable
fun BlackHoleLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlackHoleColorScheme,
        content = content
    )
}
