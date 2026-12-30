package com.ultron.hud.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * Coordinates Android SpeechRecognizer + TextToSpeech with:
 * - Generation counter kill-switch so cancelled sessions can never resurrect
 * - Barge-in support (cancels TTS immediately when user taps mic)
 * - Automatic mic pause while TTS is speaking to prevent self-triggering
 */
class UltronVoiceManager(
    context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val micRequestId = AtomicInteger(0)

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        _amplitude.value = 0.65f
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        _amplitude.value = 0f
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        _amplitude.value = 0f
                    }
                })
                ttsReady = true
            }
        }
    }

    fun startListening() {
        // Barge-in: stop speaking before opening mic
        stopSpeaking()
        val requestId = micRequestId.incrementAndGet()

        mainHandler.post {
            if (requestId != micRequestId.get()) return@post
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onError("Speech recognition service unavailable on this device.")
                return@post
            }
            destroyRecognizer()

            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (requestId != micRequestId.get()) return
                    _isListening.value = true
                    _partialText.value = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    if (requestId != micRequestId.get()) return
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _amplitude.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (requestId != micRequestId.get()) return
                    _amplitude.value = 0f
                }

                override fun onError(error: Int) {
                    if (requestId != micRequestId.get()) return
                    _isListening.value = false
                    _amplitude.value = 0f
                    val benign = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_CLIENT
                    if (!benign) {
                        onError("Voice capture error ($error).")
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (requestId != micRequestId.get()) return
                    _isListening.value = false
                    _amplitude.value = 0f
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _partialText.value = ""
                    if (text.isNotEmpty()) {
                        onFinalTranscript(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (requestId != micRequestId.get()) return
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _partialText.value = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        }
    }

    fun stopListening() {
        micRequestId.incrementAndGet()
        mainHandler.post {
            _isListening.value = false
            _amplitude.value = 0f
            _partialText.value = ""
            runCatching { speechRecognizer?.stopListening() }
            runCatching { speechRecognizer?.cancel() }
            destroyRecognizer()
        }
    }

    fun speak(text: String, rate: Float = 1.0f) {
        if (!ttsReady || text.isBlank()) return
        stopListening()
        val sanitized = text.replace(Regex("[*_`#>]"), " ").trim().take(1200)
        tts?.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
        tts?.speak(sanitized, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _amplitude.value = 0f
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun destroyRecognizer() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}
