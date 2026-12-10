package com.hfcypm.reader.core.network.word

import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Free, keyless sentence translation (MyMemory). Optional online helper. */
@Singleton
class TranslationClient @Inject constructor(private val client: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun translateToChinese(text: String): AppResult<String> = withContext(Dispatchers.IO) {
        val url = "https://api.mymemory.translated.net/get?q=" +
            java.net.URLEncoder.encode(text.take(400), "UTF-8") + "&langpair=en|zh-CN"
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError("HTTP_${response.code}", "Translation failed: ${response.code}"))
                } else {
                    val body = response.body?.string().orEmpty()
                    val translated = runCatching {
                        json.parseToJsonElement(body).jsonObject["responseData"]
                            ?.jsonObject?.get("translatedText")?.jsonPrimitive?.content
                    }.getOrNull()
                    if (translated.isNullOrBlank()) {
                        AppResult.Failure(AppError("PARSE", "No translation in response"))
                    } else {
                        AppResult.Success(translated)
                    }
                }
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }
}

/** Human-pronunciation MP3 URLs (Free Dictionary API); offline falls back to system TTS. */
@Singleton
class WordAudioClient @Inject constructor(private val client: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun audioUrl(word: String): AppResult<String?> = withContext(Dispatchers.IO) {
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/" +
            java.net.URLEncoder.encode(word.trim().lowercase(), "UTF-8")
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return@use AppResult.Success(null)
                val body = response.body?.string().orEmpty()
                val audio = runCatching {
                    val root = json.parseToJsonElement(body)
                    root.let { element ->
                        val array = element as? kotlinx.serialization.json.JsonArray ?: return@let null
                        array.firstOrNull()?.jsonObject?.get("phonetics")
                            ?.let { it as? kotlinx.serialization.json.JsonArray }
                            ?.mapNotNull { it.jsonObject["audio"]?.jsonPrimitive?.content }
                            ?.firstOrNull { it.isNotBlank() }
                    }
                }.getOrNull()
                AppResult.Success(audio)
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }
}
