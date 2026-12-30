package com.ultron.hud.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class UltronApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun buildUrl(baseUrl: String, path: String): String =
        "${baseUrl.trim().trimEnd('/')}$path"

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    suspend fun checkHealth(baseUrl: String): Result<Pair<HealthResponse, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/"))
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${body.take(120)}")
                val parsed = runCatching { json.decodeFromString<HealthResponse>(body) }
                    .getOrDefault(HealthResponse(ok = true, status = "online"))
                parsed to elapsed
            }
        }
    }

    suspend fun sendChat(
        baseUrl: String,
        apiKey: String,
        message: String,
        deep: Boolean = false,
        imageBase64: String? = null,
        imageMime: String? = null
    ): Result<ChatResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                ChatRequest.serializer(),
                ChatRequest(message, deep, imageBase64, imageMime)
            )
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/chat"))
                .addHeader("x-ultron-key", apiKey)
                .post(payload.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<ChatResponse>(body)
            }
        }
    }

    suspend fun getBrainStatus(
        baseUrl: String,
        apiKey: String,
        live: Boolean = false
    ): Result<BrainStatusResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val suffix = if (live) "/brain?live=true" else "/brain"
            val req = Request.Builder()
                .url(buildUrl(baseUrl, suffix))
                .addHeader("x-ultron-key", apiKey)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<BrainStatusResponse>(body)
            }
        }
    }

    suspend fun syncBrain(
        baseUrl: String,
        apiKey: String,
        offset: Int = 0,
        limit: Int = 30
    ): Result<SyncBrainResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("offset", offset)
                put("limit", limit)
            }.toString()
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/sync-brain"))
                .addHeader("x-ultron-key", apiKey)
                .post(payload.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<SyncBrainResponse>(body)
            }
        }
    }

    suspend fun setMode(
        baseUrl: String,
        apiKey: String,
        mode: UltronMode
    ): Result<ModeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("mode", mode.id) }.toString()
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/mode"))
                .addHeader("x-ultron-key", apiKey)
                .post(payload.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<ModeResponse>(body)
            }
        }
    }

    suspend fun getPrayerTimes(
        baseUrl: String,
        apiKey: String,
        city: String
    ): Result<PrayerResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/prayer?city=${encode(city)}"))
                .addHeader("x-ultron-key", apiKey)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<PrayerResponse>(body)
            }
        }
    }

    suspend fun setCity(
        baseUrl: String,
        apiKey: String,
        city: String
    ): Result<CityResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("city", city) }.toString()
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/city"))
                .addHeader("x-ultron-key", apiKey)
                .post(payload.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<CityResponse>(body)
            }
        }
    }

    suspend fun getMemory(
        baseUrl: String,
        apiKey: String
    ): Result<MemoryResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/memory"))
                .addHeader("x-ultron-key", apiKey)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(body)}")
                json.decodeFromString<MemoryResponse>(body)
            }
        }
    }

    suspend fun addMemoryFact(
        baseUrl: String,
        apiKey: String,
        fact: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject { put("fact", fact) }.toString()
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/memory"))
                .addHeader("x-ultron-key", apiKey)
                .post(payload.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(resp.body?.string().orEmpty())}")
            }
        }
    }

    suspend fun clearMemory(
        baseUrl: String,
        apiKey: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(buildUrl(baseUrl, "/memory?all=true"))
                .addHeader("x-ultron-key", apiKey)
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractError(resp.body?.string().orEmpty())}")
            }
        }
    }

    /**
     * Uses Open-Meteo Geocoding + Forecast APIs directly so unknown cities
     * NEVER silently fall back to Cairo.
     */
    suspend fun fetchWeather(city: String): Result<WeatherState> = withContext(Dispatchers.IO) {
        runCatching {
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${encode(city)}&count=1&language=en"
            val geoReq = Request.Builder().url(geoUrl).get().build()
            val (lat, lon, resolvedName) = client.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Geocoding failed (${resp.code})")
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val first = root["results"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?: error("City not found: $city")
                Triple(
                    first["latitude"]?.jsonPrimitive?.doubleOrNull ?: error("Missing latitude"),
                    first["longitude"]?.jsonPrimitive?.doubleOrNull ?: error("Missing longitude"),
                    first["name"]?.jsonPrimitive?.content ?: city
                )
            }

            val wxUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m"
            val wxReq = Request.Builder().url(wxUrl).get().build()
            client.newCall(wxReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Weather request failed (${resp.code})")
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val current = root["current"]?.jsonObject ?: error("Missing weather data")
                WeatherState(
                    city = resolvedName,
                    tempC = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull,
                    humidity = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull,
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    private fun extractError(body: String): String {
        return runCatching {
            val obj = json.parseToJsonElement(body) as? JsonObject
            obj?.get("error")?.jsonPrimitive?.content ?: body.take(120)
        }.getOrDefault(body.take(120).ifBlank { "Request failed" })
    }
}
