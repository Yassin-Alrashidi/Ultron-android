package com.ultron.hud.viewmodel

import android.app.ActivityManager
import android.util.Base64
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultron.hud.data.BrainStatusResponse
import com.ultron.hud.data.ChatMessage
import com.ultron.hud.data.CoreState
import com.ultron.hud.data.DeviceTelemetry
import com.ultron.hud.data.PrayerResponse
import com.ultron.hud.data.UltronApiClient
import com.ultron.hud.data.UltronMode
import com.ultron.hud.data.UltronPreferences
import com.ultron.hud.data.UltronSettings
import com.ultron.hud.data.WeatherState
import com.ultron.hud.voice.QuranRadioPlayer
import com.ultron.hud.voice.UltronSoundEffects
import com.ultron.hud.voice.UltronVoiceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class UltronViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = UltronPreferences(appContext)
    private val api = UltronApiClient()
    private val sfx = UltronSoundEffects()
    val radio = QuranRadioPlayer()

    private val _settings = MutableStateFlow(UltronSettings())
    val settings: StateFlow<UltronSettings> = _settings.asStateFlow()

    private val _bootComplete = MutableStateFlow(false)
    val bootComplete: StateFlow<Boolean> = _bootComplete.asStateFlow()

    private val _bootStatus = MutableStateFlow("INITIALIZING NEURAL CORE...")
    val bootStatus: StateFlow<String> = _bootStatus.asStateFlow()

    private val _bootProgress = MutableStateFlow(0.1f)
    val bootProgress: StateFlow<Float> = _bootProgress.asStateFlow()

    private val _isOnline = MutableStateFlow(false)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _pingMs = MutableStateFlow<Long?>(null)
    val pingMs: StateFlow<Long?> = _pingMs.asStateFlow()

    private val _workerVersion = MutableStateFlow("v9.3")
    val workerVersion: StateFlow<String> = _workerVersion.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _draftInput = MutableStateFlow("")
    val draftInput: StateFlow<String> = _draftInput.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _shockwaveTrigger = MutableStateFlow(0)
    val shockwaveTrigger: StateFlow<Int> = _shockwaveTrigger.asStateFlow()

    private val _attachedImage = MutableStateFlow<ByteArray?>(null)
    val attachedImage: StateFlow<ByteArray?> = _attachedImage.asStateFlow()

    fun attachImage(bytes: ByteArray) {
        _attachedImage.value = bytes
        showToast("Photo attached — add a question or tap Send.")
    }

    fun clearAttachedImage() {
        _attachedImage.value = null
    }

    private val _brainStatus = MutableStateFlow<BrainStatusResponse?>(null)
    val brainStatus: StateFlow<BrainStatusResponse?> = _brainStatus.asStateFlow()

    private val _isSyncingBrain = MutableStateFlow(false)
    val isSyncingBrain: StateFlow<Boolean> = _isSyncingBrain.asStateFlow()

    private val _memoryFacts = MutableStateFlow<List<String>>(emptyList())
    val memoryFacts: StateFlow<List<String>> = _memoryFacts.asStateFlow()

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _prayerTimes = MutableStateFlow<PrayerResponse?>(null)
    val prayerTimes: StateFlow<PrayerResponse?> = _prayerTimes.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _clockText = MutableStateFlow(currentClock())
    val clockText: StateFlow<String> = _clockText.asStateFlow()

    // Pomodoro Focus Timer (default 25 min)
    private val _pomodoroSeconds = MutableStateFlow(25 * 60)
    val pomodoroSeconds: StateFlow<Int> = _pomodoroSeconds.asStateFlow()

    private val _pomodoroRunning = MutableStateFlow(false)
    val pomodoroRunning: StateFlow<Boolean> = _pomodoroRunning.asStateFlow()

    val voice = UltronVoiceManager(
        context = appContext,
        onFinalTranscript = { transcript ->
            sendMessage(transcript, fromVoice = true)
        },
        onError = { msg ->
            showToast(msg)
        }
    )

    val coreState: StateFlow<CoreState> = combine(
        _settings,
        voice.isListening,
        _isBusy,
        voice.isSpeaking
    ) { s, listening, busy, speaking ->
        when {
            s.mode == UltronMode.SLEEP -> CoreState.SLEEPING
            listening -> CoreState.LISTENING
            busy -> CoreState.THINKING
            speaking -> CoreState.SPEAKING
            else -> CoreState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CoreState.IDLE)

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { loaded ->
                _settings.value = loaded
            }
        }
        runBootSequence()
        startClockAndTelemetryLoop()
        startPomodoroLoop()
    }

    private fun runBootSequence() {
        viewModelScope.launch {
            val loaded = prefs.settingsFlow.first()
            _settings.value = loaded

            _bootStatus.value = "LOADING LOCAL DATASTORE..."
            _bootProgress.value = 0.28f
            delay(280)

            _bootStatus.value = "HANDSHAKING WITH ULTRON BRAIN..."
            _bootProgress.value = 0.58f
            val health = api.checkHealth(loaded.baseUrl)
            health.onSuccess { (resp, elapsed) ->
                _isOnline.value = true
                _pingMs.value = elapsed
                _workerVersion.value = resp.version.ifBlank { "v9.3" }
                _bootStatus.value = "CORE ONLINE // ${elapsed}ms"
            }.onFailure {
                _isOnline.value = false
                _pingMs.value = null
                _bootStatus.value = "CORE OFFLINE // LOCAL STANDBY"
            }
            _bootProgress.value = 0.85f
            delay(320)

            if (loaded.apiKey.isNotBlank() && _isOnline.value) {
                refreshBrainStatus()
                refreshPrayerTimes()
                refreshMemory()
            }
            refreshWeather(loaded.city)

            _bootProgress.value = 1.0f
            _bootStatus.value = "ALL SYSTEMS NOMINAL"
            sfx.playBoot(loaded.sfxEnabled)
            delay(280)
            _bootComplete.value = true
        }
    }

    private fun startClockAndTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                _clockText.value = currentClock()
                _telemetry.value = readDeviceTelemetry()
                delay(5000)
            }
        }
    }

    private fun startPomodoroLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_pomodoroRunning.value && _pomodoroSeconds.value > 0) {
                    _pomodoroSeconds.value -= 1
                    if (_pomodoroSeconds.value == 0) {
                        _pomodoroRunning.value = false
                        sfx.playModeSwitch(_settings.value.sfxEnabled)
                        showToast("Focus session complete.")
                    }
                }
            }
        }
    }

    fun updateDraft(text: String) {
        _draftInput.value = text
    }

    fun onCoreTapped() {
        _shockwaveTrigger.value += 1
        sfx.playPulse(_settings.value.sfxEnabled)
        if (_settings.value.mode == UltronMode.SLEEP) {
            showToast("ULTRON is in SLEEP mode. Switch mode to wake.")
            return
        }
        if (voice.isSpeaking.value) {
            // Barge-in stop speaking and start listening
            voice.startListening()
            return
        }
        if (voice.isListening.value) {
            voice.stopListening()
        } else {
            voice.startListening()
        }
    }

    fun stopAllVoice() {
        voice.stopListening()
        voice.stopSpeaking()
        showToast("Audio halted.")
    }

    fun sendCurrentDraft(deep: Boolean = false) {
        val text = _draftInput.value.trim()
        if (text.isEmpty()) return
        sendMessage(text, deep = deep, fromVoice = false)
    }

    /**
     * Never clears the user's draft if busy or missing API key.
     */
    fun sendMessage(rawText: String, deep: Boolean = false, fromVoice: Boolean = false) {
        val imgBytes = _attachedImage.value
        val text = rawText.trim().ifEmpty { if (imgBytes != null) "Describe and analyze this image." else "" }
        if (text.isEmpty()) return

        val s = _settings.value
        if (s.mode == UltronMode.SLEEP) {
            showToast("SLEEP mode active — zero API calls allowed.")
            return
        }
        if (_isBusy.value) {
            showToast("Processing previous request...")
            return
        }
        if (s.apiKey.isBlank()) {
            showToast("Set your x-ultron-key in Control Deck > Settings first.")
            return
        }

        if (!fromVoice) _draftInput.value = ""
        if (!fromVoice) _attachedImage.value = null
        _isBusy.value = true

        appendMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = text,
                timestamp = shortTime(),
                imageBytes = if (!fromVoice) imgBytes else null
            )
        )

        val imgB64 = if (!fromVoice && imgBytes != null) {
            Base64.encodeToString(imgBytes, Base64.NO_WRAP)
        } else null
        val imgMime = if (imgB64 != null) "image/jpeg" else null

        viewModelScope.launch {
            val result = api.sendChat(s.baseUrl, s.apiKey, text, deep, imgB64, imgMime)
            result.onSuccess { resp ->
                _isOnline.value = true
                if (resp.modeSwitched) {
                    val newMode = UltronMode.fromId(resp.mode)
                    _settings.value = _settings.value.copy(mode = newMode)
                    prefs.updateMode(newMode)
                    sfx.playModeSwitch(_settings.value.sfxEnabled)
                }
                appendMessage(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = resp.reply,
                        timestamp = shortTime(),
                        provider = resp.provider,
                        totalMs = resp.totalMs,
                        brainHits = resp.brainHits
                    )
                )
                if (!resp.autoSavedFact.isNullOrBlank()) {
                    showToast("Memory saved: ${resp.autoSavedFact}")
                    refreshMemory()
                }
                if (s.ttsEnabled && s.mode != UltronMode.SLEEP) {
                    voice.speak(resp.reply, s.voiceSpeed)
                }
            }.onFailure { err ->
                if (!fromVoice && _draftInput.value.isBlank()) {
                    _draftInput.value = text // preserve message on failure
                }
                appendMessage(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = "Connection error: ${err.message ?: "Request failed"}",
                        timestamp = shortTime(),
                        isError = true
                    )
                )
            }
            _isBusy.value = false
        }
    }

    fun switchMode(mode: UltronMode) {
        viewModelScope.launch {
            _settings.value = _settings.value.copy(mode = mode)
            prefs.updateMode(mode)
            _shockwaveTrigger.value += 1
            sfx.playModeSwitch(_settings.value.sfxEnabled)

            if (mode == UltronMode.SLEEP) {
                voice.stopListening()
                voice.stopSpeaking()
            }

            val s = _settings.value
            if (s.apiKey.isNotBlank() && mode != UltronMode.SLEEP) {
                api.setMode(s.baseUrl, s.apiKey, mode)
            }
            showToast("Mode switched to ${mode.label}.")
        }
    }

    fun saveSettings(updated: UltronSettings) {
        viewModelScope.launch {
            val clean = updated.copy(
                baseUrl = updated.baseUrl.trim().trimEnd('/').ifBlank { UltronSettings.DEFAULT_BASE_URL },
                city = updated.city.trim().ifBlank { "Suez" }
            )
            prefs.saveSettings(clean)
            _settings.value = clean
            showToast("Configuration saved.")

            api.checkHealth(clean.baseUrl).onSuccess { (resp, elapsed) ->
                _isOnline.value = true
                _pingMs.value = elapsed
                _workerVersion.value = resp.version.ifBlank { "v9.3" }
            }.onFailure {
                _isOnline.value = false
                _pingMs.value = null
            }

            if (clean.apiKey.isNotBlank()) {
                api.setCity(clean.baseUrl, clean.apiKey, clean.city)
                refreshBrainStatus()
                refreshPrayerTimes()
                refreshMemory()
            }
            refreshWeather(clean.city)
        }
    }

    fun refreshHealth() {
        viewModelScope.launch {
            api.checkHealth(_settings.value.baseUrl).onSuccess { (resp, elapsed) ->
                _isOnline.value = true
                _pingMs.value = elapsed
                _workerVersion.value = resp.version.ifBlank { "v9.3" }
            }.onFailure {
                _isOnline.value = false
                _pingMs.value = null
            }
        }
    }

    fun refreshBrainStatus(live: Boolean = false) {
        val s = _settings.value
        if (s.apiKey.isBlank()) return
        viewModelScope.launch {
            api.getBrainStatus(s.baseUrl, s.apiKey, live).onSuccess {
                _brainStatus.value = it
            }.onFailure {
                showToast("Brain status error: ${it.message}")
            }
        }
    }

    fun syncBrain() {
        val s = _settings.value
        if (s.apiKey.isBlank()) {
            showToast("Missing API key.")
            return
        }
        if (_isSyncingBrain.value) return
        _isSyncingBrain.value = true
        viewModelScope.launch {
            var offset = 0
            var syncedTotal = 0
            var keepGoing = true
            while (keepGoing) {
                val res = api.syncBrain(s.baseUrl, s.apiKey, offset, 30)
                val body = res.getOrNull()
                if (body == null) {
                    showToast("Sync failed: ${res.exceptionOrNull()?.message}")
                    break
                }
                syncedTotal += body.synced
                if (body.done || body.nextOffset == null || body.nextOffset <= offset) {
                    keepGoing = false
                } else {
                    offset = body.nextOffset
                }
            }
            _isSyncingBrain.value = false
            refreshBrainStatus()
            showToast("Second Brain synced ($syncedTotal files updated).")
        }
    }

    fun refreshMemory() {
        val s = _settings.value
        if (s.apiKey.isBlank()) return
        viewModelScope.launch {
            api.getMemory(s.baseUrl, s.apiKey).onSuccess {
                _memoryFacts.value = it.facts
            }
        }
    }

    fun addMemoryFact(fact: String) {
        val s = _settings.value
        if (fact.isBlank() || s.apiKey.isBlank()) return
        viewModelScope.launch {
            api.addMemoryFact(s.baseUrl, s.apiKey, fact.trim()).onSuccess {
                refreshMemory()
                showToast("Fact saved to KV memory.")
            }.onFailure {
                showToast("Failed to save fact.")
            }
        }
    }

    fun clearAllMemoryConfirmed() {
        val s = _settings.value
        if (s.apiKey.isBlank()) return
        viewModelScope.launch {
            api.clearMemory(s.baseUrl, s.apiKey).onSuccess {
                _memoryFacts.value = emptyList()
                showToast("Memory cleared.")
            }.onFailure {
                showToast("Failed to clear memory.")
            }
        }
    }

    fun clearConversationConfirmed() {
        _messages.value = emptyList()
        showToast("Conversation cleared.")
    }

    fun refreshWeather(city: String = _settings.value.city) {
        viewModelScope.launch {
            _weather.value = _weather.value.copy(isLoading = true, error = null)
            api.fetchWeather(city).onSuccess {
                _weather.value = it
            }.onFailure { err ->
                _weather.value = WeatherState(
                    city = city,
                    tempC = null,
                    humidity = null,
                    isLoading = false,
                    error = err.message ?: "Weather unavailable"
                )
            }
        }
    }

    fun refreshPrayerTimes() {
        val s = _settings.value
        if (s.apiKey.isBlank()) return
        viewModelScope.launch {
            api.getPrayerTimes(s.baseUrl, s.apiKey, s.city).onSuccess {
                _prayerTimes.value = it
            }
        }
    }

    fun togglePomodoro() {
        _pomodoroRunning.value = !_pomodoroRunning.value
        sfx.playPulse(_settings.value.sfxEnabled)
    }

    fun resetPomodoro(minutes: Int = 25) {
        _pomodoroRunning.value = false
        _pomodoroSeconds.value = minutes * 60
    }

    fun dismissToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
        viewModelScope.launch {
            delay(3200)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

    private fun appendMessage(msg: ChatMessage) {
        _messages.value = (_messages.value + msg).takeLast(60)
    }

    private fun readDeviceTelemetry(): DeviceTelemetry {
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val ramPct = if (mi.totalMem > 0) (((mi.totalMem - mi.availMem) * 100) / mi.totalMem).toInt() else 0

        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.getNetworkCapabilities(cm.activeNetwork)
        val connected = net?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        return DeviceTelemetry(pct, charging, ramPct, connected)
    }

    private fun currentClock(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    private fun shortTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    override fun onCleared() {
        super.onCleared()
        voice.release()
        radio.stop()
        sfx.release()
    }
}
