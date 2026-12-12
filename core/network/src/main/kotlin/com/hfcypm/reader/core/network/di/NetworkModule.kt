/**
 * NetworkModule.kt — 网络层依赖注入与通用 HTTP 客户端（core:network）
 *
 * 职责：
 * 1. [NetworkModule]：提供 OkHttpClient 单例（连接 10s / 读取 20s 超时）；
 * 2. [ReaderHttpClient]：极简 GET 传输封装，供未来的远程目录使用。
 * 所有网络调用都在 IO 调度器执行，绝不阻塞 UI 线程。
 */
package com.hfcypm.reader.core.network.di

import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** 网络 Hilt 模块：OkHttpClient 单例。 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** 全局共享的 OkHttpClient（统一超时配置）。 */
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS) // 连接超时 10s
        .readTimeout(20, TimeUnit.SECONDS)    // 读取超时 20s
        .build()
}

/** 极简 GET 传输封装（为未来的远程目录预留）；从不在 UI 线程调用。 */
class ReaderHttpClient @Inject constructor(private val client: OkHttpClient) {

    /**
     * 发起 GET 请求并返回响应体字符串。
     * 安全约束：仅允许 HTTPS（或本地回环测试地址）。
     */
    suspend fun get(url: String): AppResult<String> = withContext(Dispatchers.IO) {
        require(url.startsWith("https://") || url.startsWith("http://127.0.0.1:") || url.startsWith("http://localhost:")) { "Only HTTPS or loopback test URLs are allowed" }
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError("HTTP_${response.code}", "Request failed: ${response.code}"))
                } else {
                    AppResult.Success(response.body?.string().orEmpty())
                }
            }
        } catch (error: IOException) {
            AppResult.Failure(AppError("NETWORK", error.message ?: "Network unavailable"))
        }
    }
}
