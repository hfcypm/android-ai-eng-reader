package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.TranslateRepository
import com.hfcypm.reader.core.network.word.TranslationClient
import javax.inject.Inject

class DefaultTranslateRepository @Inject constructor(
    private val translationClient: TranslationClient,
) : TranslateRepository {
    override suspend fun translate(text: String): AppResult<String> =
        translationClient.translateToChinese(text)
}
