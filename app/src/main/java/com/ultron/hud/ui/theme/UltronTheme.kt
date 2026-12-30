package com.ultron.hud.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ultron.hud.data.UltronMode

/**
 * Quiet Matte Obsidian + Surgical Acid Lime (#C8F135)
 * Zero generic blue AI templates — calm, editorial, tactile.
 */
object UltronColors {
    val Bg = Color(0xFF0E0E0E)
    val Surface = Color(0xFF141414)
    val SurfaceElevated = Color(0xFF1C1C1C)
    val Border = Color(0xFF242424)
    val BorderStrong = Color(0xFF333333)

    val TextPrimary = Color(0xFFF2F0EC)
    val TextSecondary = Color(0xFF8A8780)
    val TextMuted = Color(0xFF5A5752)

    val UltronAccent = Color(0xFFC8F135) // electric acid lime
    val JarvisAccent = Color(0xFFF2C94C) // warm sand gold
    val SleepAccent = Color(0xFF8A7348)  // muted amber

    val Online = Color(0xFFC8F135)
    val Danger = Color(0xFFEF6B5B)

    fun accentFor(mode: UltronMode): Color = when (mode) {
        UltronMode.ULTRON -> UltronAccent
        UltronMode.JARVIS -> JarvisAccent
        UltronMode.SLEEP -> SleepAccent
    }
}

private val UltronDarkScheme = darkColorScheme(
    primary = UltronColors.UltronAccent,
    secondary = UltronColors.JarvisAccent,
    background = UltronColors.Bg,
    surface = UltronColors.Surface,
    surfaceVariant = UltronColors.SurfaceElevated,
    onPrimary = Color(0xFF0E0E0E),
    onBackground = UltronColors.TextPrimary,
    onSurface = UltronColors.TextPrimary
)

@Composable
fun UltronTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UltronDarkScheme,
        content = content
    )
}
