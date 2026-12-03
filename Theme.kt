package com.ahs.cloud.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CreamBg = Color(0xFFF6F5F0)
val SurfaceWhite = Color(0xFFFFFFFF)
val InkDark = Color(0xFF121212)
val MutedText = Color(0xFF6B6B66)
val AccentBlue = Color(0xFF2563EB)
val ArchiveGold = Color(0xFFB8861B)
val ArchiveGoldSoft = Color(0xFFF7F0DC)
val OnlineGreen = Color(0xFF16A34A)
val AlertRed = Color(0xFFEF4444)

private val AhsLightColors = lightColorScheme(
    primary = InkDark,
    onPrimary = SurfaceWhite,
    secondary = AccentBlue,
    onSecondary = SurfaceWhite,
    background = CreamBg,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark
)

@Composable
fun AhsCloudTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AhsLightColors,
        content = content
    )
}
