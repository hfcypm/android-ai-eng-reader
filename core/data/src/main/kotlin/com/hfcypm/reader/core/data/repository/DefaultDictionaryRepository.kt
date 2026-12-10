package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.dict.DictionaryDataSource
import com.hfcypm.reader.core.domain.levels.WordLevels
import com.hfcypm.reader.core.domain.repository.DictionaryRepository
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import javax.inject.Inject

class DefaultDictionaryRepository @Inject constructor(
    private val dataSource: DictionaryDataSource,
) : DictionaryRepository {
    override suspend fun lookup(word: String): AppResult<WordEntry?> =
        AppResult.Success(dataSource.lookup(word))

    override suspend fun lookupAll(words: Set<String>): Map<String, WordEntry> =
        dataSource.lookupAll(words)

    override suspend fun isAboveLevel(word: String, level: VocabularyLevel): Boolean {
        val entry = dataSource.lookup(word) ?: return false
        return WordLevels.isAboveLevel(entry, level)
    }
}
