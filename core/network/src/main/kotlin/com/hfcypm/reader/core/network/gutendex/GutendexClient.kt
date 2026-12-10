package com.hfcypm.reader.core.network.gutendex

import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class GutendexResponse(
    val count: Int = 0,
    val results: List<GutendexBookDto> = emptyList(),
)

@Serializable
data class GutendexBookDto(
    val id: Int = 0,
    val title: String = "",
    val authors: List<GutendexAuthorDto> = emptyList(),
    val subjects: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val formats: Map<String, String> = emptyMap(),
    @SerialName("download_count") val downloadCount: Int = 0,
)

@Serializable
data class GutendexAuthorDto(val name: String = "")

/**
 * Gutendex is a free, keyless JSON index of Project Gutenberg. The client only
 * performs HTTPS GETs and returns DTOs; mapping to domain models happens in :core:data.
 */
@Singleton
class GutendexClient @Inject constructor(private val client: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun search(query: String): AppResult<GutendexResponse> = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/books?search=${java.net.URLEncoder.encode(query, "UTF-8")}"
        execute(url) { body -> json.decodeFromString(GutendexResponse.serializer(), body) }
    }

    /** Downloads raw file bytes (EPUB container or plain text). */
    suspend fun download(url: String): AppResult<ByteArray> = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError("HTTP_${response.code}", "Download failed: ${response.code}"))
                } else {
                    AppResult.Success(response.body?.bytes() ?: ByteArray(0))
                }
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }

    private inline fun <T> execute(url: String, parse: (String) -> T): AppResult<T> {
        require(url.startsWith("https://") || url.startsWith("http://127.0.0.1:") || url.startsWith("http://localhost:")) {
            "Only HTTPS or loopback test URLs are allowed"
        }
        return try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError("HTTP_${response.code}", "Request failed: ${response.code}"))
                } else {
                    val body = response.body?.string().orEmpty()
                    runCatching { AppResult.Success(parse(body)) }
                        .getOrElse { AppResult.Failure(AppError("PARSE", "Malformed catalog response")) }
                }
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }

    companion object {
        const val BASE_URL = "https://gutendex.com"
    }
}
