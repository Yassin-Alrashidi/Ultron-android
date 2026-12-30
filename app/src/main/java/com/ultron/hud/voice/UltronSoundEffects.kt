package com.ultron.hud.voice

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Reuses a single ToneGenerator instance (avoiding Android audio resource leaks)
 * for subtle Stark HUD clicks, mode transitions, and shockwave pulses.
 */
class UltronSoundEffects {

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 28)
    }.getOrNull()

    fun playPulse(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 55) }
    }

    fun playModeSwitch(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 90) }
    }

    fun playBoot(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 120) }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
