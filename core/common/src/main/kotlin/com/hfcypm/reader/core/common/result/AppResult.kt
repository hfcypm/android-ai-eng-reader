/**
 * AppResult.kt — 统一的结果封装类型（core:common）
 *
 * 职责：为跨层调用（网络/数据库/文件）提供成功/失败的统一封装，
 * 避免直接抛异常穿透各层；失败时携带结构化的 [AppError] 错误码与信息。
 */
package com.hfcypm.reader.core.common.result

/** 统一操作结果密封接口：要么携带数据成功，要么携带错误失败。 */
sealed interface AppResult<out T> {

    /** 成功分支：携带结果数据 [data]。 */
    data class Success<T>(val data: T) : AppResult<T>

    /** 失败分支：携带结构化错误 [error]。 */
    data class Failure(val error: AppError) : AppResult<Nothing>
}

/** 结构化错误：[code] 为机器可读错误码，[message] 为面向用户的描述文本。 */
data class AppError(val code: String, val message: String)

/**
 * 对成功结果做映射转换；失败结果原样透传。
 *
 * @param transform 成功数据的转换函数
 * @return 转换后的新 [AppResult]
 */
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}
