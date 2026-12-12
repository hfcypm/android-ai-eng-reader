/**
 * RemoteWordServices.kt — 在线词汇辅助服务（core:network）
 *
 * 职责：
 * 1. [TranslationClient]：MyMemory 免费免密钥句子翻译（英→中）；
 * 2. [WordAudioClient]：Free Dictionary API 查询真人发音 MP3 链接。
 * 两者均为可选增强：离线时分别回退为"原文展示"和"系统 TTS"。
 */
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

/** 免费免密钥句子翻译（MyMemory）。可选的在线辅助能力。 */
@Singleton
class TranslationClient @Inject constructor(private val client: OkHttpClient) {

    /** JSON 解析器：忽略未知字段。 */
    private val json = Json { ignoreUnknownKeys = true }

    /** 翻译英文句子为中文（截取前 400 字符，超出部分丢弃）。 */
    suspend fun translateToChinese(text: String): AppResult<String> = withContext(Dispatchers.IO) {
        val url = "https://api.mymemory.translated.net/get?q=" +
            java.net.URLEncoder.encode(text.take(400), "UTF-8") + "&langpair=en|zh-CN"
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError("HTTP_${response.code}", "Translation failed: ${response.code}"))
                } else {
                    val body = response.body?.string().orEmpty()
                    // 从 responseData.translatedText 提取译文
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

/** 真人发音 MP3 链接查询（Free Dictionary API）；离线时回退系统 TTS。 */
@Singleton
class WordAudioClient @Inject constructor(private val client: OkHttpClient) {

    /** JSON 解析器：忽略未知字段。 */
    private val json = Json { ignoreUnknownKeys = true }

    /** 查询单词的真人发音 MP3 链接；无音频/未收录时返回 Success(null)。 */
    suspend fun audioUrl(word: String): AppResult<String?> = withContext(Dispatchers.IO) {
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/" +
            java.net.URLEncoder.encode(word.trim().lowercase(), "UTF-8")
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return@use AppResult.Success(null)
                val body = response.body?.string().orEmpty()
                // 从 phonetics[].audio 中取第一条非空音频链接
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
