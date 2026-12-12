/**
 * DefaultTranslateRepository.kt — 在线翻译仓储实现（core:data）
 *
 * 职责：实现 [TranslateRepository] 契约，委托给网络层
 * [TranslationClient]（MyMemory API）。离线时调用方回退为原文展示，
 * 应用核心功能不依赖本模块。
 */
package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.TranslateRepository
import com.hfcypm.reader.core.network.word.TranslationClient
import javax.inject.Inject

/** 在线翻译仓储默认实现。 */
class DefaultTranslateRepository @Inject constructor(
    private val translationClient: TranslationClient,
) : TranslateRepository {

    /** 翻译句子为中文（失败返回 Failure，调用方回退原文）。 */
    override suspend fun translate(text: String): AppResult<String> =
        translationClient.translateToChinese(text)
}
