package com.ultron.hud.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class UltronMode(val id: String, val label: String) {
    ULTRON("ultron", "ULTRON"),
    JARVIS("jarvis", "JARVIS"),
    SLEEP("sleep", "SLEEP");

    companion object {
        fun fromId(value: String?): UltronMode =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) } ?: ULTRON
    }
}

enum class CoreState(val label: String) {
    IDLE("STANDBY"),
    LISTENING("LISTENING"),
    THINKING("PROCESSING"),
    SPEAKING("SPEAKING"),
    SLEEPING("OFFLINE // SLEEP")
}

@Serializable
data class HealthResponse(
    val ok: Boolean = true,
    val status: String = "online",
    val version: String = "v9.3"
)

@Serializable
data class SkippedFile(
    val path: String = "",
    val kb: Double = 0.0,
    val reason: String = ""
)

@Serializable
data class BrainStatusResponse(
    @SerialName("indexed_total") val indexedTotal: Int = 0,
    @SerialName("indexed_count") val indexedCount: Int = 0,
    @SerialName("skipped_count") val skippedCount: Int = 0,
    @SerialName("github_total_md_txt") val githubTotalMdTxt: Int = 0,
    @SerialName("skipped_files") val skippedFiles: List<SkippedFile> = emptyList()
) {
    val totalIndexed: Int get() = if (indexedCount > 0) indexedCount else indexedTotal
}

@Serializable
data class SyncBrainResponse(
    val ok: Boolean = false,
    val synced: Int = 0,
    val offset: Int = 0,
    @SerialName("next_offset") val nextOffset: Int? = null,
    val done: Boolean = false,
    val total: Int = 0
)

@Serializable
data class ModeResponse(
    val mode: String = "ultron",
    val ok: Boolean = true
)

@Serializable
data class CityResponse(
    val city: String = "Suez",
    val ok: Boolean = true
)

@Serializable
data class PrayerResponse(
    val city: String = "",
    val timings: Map<String, String> = emptyMap(),
    val date: String = ""
)

@Serializable
data class MemoryResponse(
    val facts: List<String> = emptyList(),
    val ok: Boolean = true
)

@Serializable
data class ChatRequest(
    val message: String,
    val deep: Boolean = false,
    @SerialName("image_base64") val imageBase64: String? = null,
    @SerialName("image_mime") val imageMime: String? = null
)

@Serializable
data class ChatResponse(
    val reply: String = "",
    val provider: String = "",
    val model: String = "",
    @SerialName("fallback_used") val fallbackUsed: Boolean = false,
    @SerialName("fallback_reason") val fallbackReason: String? = null,
    val mode: String = "ultron",
    @SerialName("mode_switched") val modeSwitched: Boolean = false,
    val city: String = "",
    @SerialName("indexed_count") val indexedCount: Int = 0,
    @SerialName("hits_count") val hitsCount: Int = 0,
    @SerialName("brain_hits") val brainHits: List<String> = emptyList(),
    @SerialName("retrieval_ms") val retrievalMs: Int = 0,
    @SerialName("provider_ms") val providerMs: Int = 0,
    @SerialName("total_ms") val totalMs: Int = 0,
    @SerialName("auto_saved_fact") val autoSavedFact: String? = null,
    @SerialName("finishReason") val finishReason: String? = null
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val provider: String = "",
    val totalMs: Int = 0,
    val brainHits: List<String> = emptyList(),
    val isError: Boolean = false,
    val imageBytes: ByteArray? = null
)

data class WeatherState(
    val city: String = "",
    val tempC: Double? = null,
    val humidity: Int? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class DeviceTelemetry(
    val batteryPct: Int = 100,
    val isCharging: Boolean = false,
    val ramUsedPct: Int = 0,
    val isNetworkConnected: Boolean = true
)

data class UltronSettings(
    val baseUrl: String = DEFAULT_BASE_URL,
    val apiKey: String = "",
    val city: String = "Suez",
    val mode: UltronMode = UltronMode.ULTRON,
    val ttsEnabled: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val sfxEnabled: Boolean = true,
    val powerSaveMode: Boolean = false
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://ultron-brain.yassin-alrashidi-1989.workers.dev"
    }
}
