package com.ultron.hud.voice

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class QuranRadioPlayer {

    private var player: MediaPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun toggle() {
        if (_isPlaying.value || _isBuffering.value) {
            stop()
        } else {
            start()
        }
    }

    fun start() {
        stop()
        _error.value = null
        _isBuffering.value = true
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(STREAM_URL)
                setOnPreparedListener {
                    _isBuffering.value = false
                    _isPlaying.value = true
                    it.start()
                }
                setOnErrorListener { _, _, _ ->
                    _isBuffering.value = false
                    _isPlaying.value = false
                    _error.value = "Stream unavailable."
                    true
                }
                prepareAsync()
            }
            player = mp
        }.onFailure {
            _isBuffering.value = false
            _isPlaying.value = false
            _error.value = it.message ?: "Unable to start stream."
        }
    }

    fun stop() {
        _isBuffering.value = false
        _isPlaying.value = false
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    companion object {
        const val STREAM_URL = "https://stream.radiojar.com/8s5u5tpdtwzuv"
    }
}
