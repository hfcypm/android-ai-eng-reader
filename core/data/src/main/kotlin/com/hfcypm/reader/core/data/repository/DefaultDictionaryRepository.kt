/**
 * DefaultDictionaryRepository.kt — 离线词典仓储实现（core:data）
 *
 * 职责：实现 [DictionaryRepository] 契约——基于内置 ECDICT 精简库的
 * 单词/批量查询，以及"是否超纲"判定（委托 WordLevels）。
 */
package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.dict.DictionaryDataSource
import com.hfcypm.reader.core.domain.levels.WordLevels
import com.hfcypm.reader.core.domain.repository.DictionaryRepository
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import javax.inject.Inject

/** 离线词典仓储默认实现。 */
class DefaultDictionaryRepository @Inject constructor(
    private val dataSource: DictionaryDataSource,
) : DictionaryRepository {

    /** 查询单词释义；词库未收录返回 Success(null)。 */
    override suspend fun lookup(word: String): AppResult<WordEntry?> =
        AppResult.Success(dataSource.lookup(word))

    /** 批量查询（生词透视高亮用）。 */
    override suspend fun lookupAll(words: Set<String>): Map<String, WordEntry> =
        dataSource.lookupAll(words)

    /** 判断单词是否超纲；词库未收录的词视为不超纲（不高亮）。 */
    override suspend fun isAboveLevel(word: String, level: VocabularyLevel): Boolean {
        val entry = dataSource.lookup(word) ?: return false
        return WordLevels.isAboveLevel(entry, level)
    }
}
