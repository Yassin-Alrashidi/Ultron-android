package com.ultron.hud.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ultron.hud.data.UltronMode

object UltronColors {
    val Void = Color(0xFF02060C)
    val Panel = Color(0xCC06111D)
    val PanelElevated = Color(0xE60A1929)
    val BorderMuted = Color(0x3338BDF8)

    val UltronPrimary = Color(0xFF38BDF8)
    val UltronAccent = Color(0xFFEF4444)

    val JarvisPrimary = Color(0xFF22D3EE)
    val JarvisAccent = Color(0xFFFBBF24)

    val SleepPrimary = Color(0xFFF59E0B)
    val SleepAccent = Color(0xFF92400E)

    val TextPrimary = Color(0xFFE0F2FE)
    val TextSecondary = Color(0xFF94A3B8)
    val Online = Color(0xFF34D399)
    val Offline = Color(0xFFF87171)

    fun primaryFor(mode: UltronMode): Color = when (mode) {
        UltronMode.ULTRON -> UltronPrimary
        UltronMode.JARVIS -> JarvisPrimary
        UltronMode.SLEEP -> SleepPrimary
    }

    fun accentFor(mode: UltronMode): Color = when (mode) {
        UltronMode.ULTRON -> UltronAccent
        UltronMode.JARVIS -> JarvisAccent
        UltronMode.SLEEP -> SleepAccent
    }
}

private val UltronDarkScheme = darkColorScheme(
    primary = UltronColors.UltronPrimary,
    secondary = UltronColors.UltronAccent,
    background = UltronColors.Void,
    surface = UltronColors.Panel,
    onPrimary = UltronColors.Void,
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
