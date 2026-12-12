/**
 * GutendexClient.kt — Gutendex 公版书目录客户端（core:network）
 *
 * 职责：访问 Gutendex（古登堡计划的免费 JSON 索引，无需 API key）：
 * 关键字搜索书籍、下载全文原始字节（EPUB 容器或纯文本）。
 * 本类只做 HTTPS GET 与 DTO 反序列化；到领域模型的映射在 :core:data。
 */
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

/** Gutendex 搜索响应（count + 书籍列表）。 */
@Serializable
data class GutendexResponse(
    val count: Int = 0,
    val results: List<GutendexBookDto> = emptyList(),
)

/** Gutendex 书籍条目 DTO。 */
@Serializable
data class GutendexBookDto(
    val id: Int = 0,
    val title: String = "",
    val authors: List<GutendexAuthorDto> = emptyList(),
    val subjects: List<String> = emptyList(),   // 主题标签（取前 3 个做简介）
    val languages: List<String> = emptyList(),
    val formats: Map<String, String> = emptyMap(), // MIME → 下载 URL
    @SerialName("download_count") val downloadCount: Int = 0,
)

/** Gutendex 作者条目 DTO。 */
@Serializable
data class GutendexAuthorDto(val name: String = "")

/**
 * Gutendex 是古登堡计划的免费免密钥 JSON 索引。客户端只做 HTTPS GET
 * 并返回 DTO；映射到领域模型在 :core:data 完成。
 */
@Singleton
class GutendexClient @Inject constructor(private val client: OkHttpClient) {

    /** JSON 解析器：忽略未知字段（接口字段会增减）。 */
    private val json = Json { ignoreUnknownKeys = true }

    /** 按关键字搜索书籍。 */
    suspend fun search(query: String): AppResult<GutendexResponse> = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/books?search=${java.net.URLEncoder.encode(query, "UTF-8")}"
        execute(url) { body -> json.decodeFromString(GutendexResponse.serializer(), body) }
    }

    /** 下载原始文件字节（EPUB 容器或纯文本）。 */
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

    /** 通用请求执行：安全校验（仅 HTTPS/回环）→ GET → 解析响应体。 */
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
                    // 响应体解析失败按 PARSE 错误返回，不抛异常
                    runCatching { AppResult.Success(parse(body)) }
                        .getOrElse { AppResult.Failure(AppError("PARSE", "Malformed catalog response")) }
                }
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }

    companion object {
        /** Gutendex 服务根地址。 */
        const val BASE_URL = "https://gutendex.com"
    }
}
