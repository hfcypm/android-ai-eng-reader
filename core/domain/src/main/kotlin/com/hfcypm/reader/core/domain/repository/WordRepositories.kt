/**
 * WordRepositories.kt — 词汇相关仓储契约（core:domain）
 *
 * 职责：定义离线词典 [DictionaryRepository]、生词本 [WordBookRepository]
 * 与在线例句翻译 [TranslateRepository] 的接口。实现位于 core:data。
 */
package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.model.UserWord
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import kotlinx.coroutines.flow.Flow

/** 内置离线词典（ECDICT 精简库 word_dict.db）。 */
interface DictionaryRepository {

    /** 查询单词释义；词库未收录时返回 Success(null)。 */
    suspend fun lookup(word: String): AppResult<WordEntry?>

    /** 批量查询（供生词透视高亮使用）；未收录的词不出现在结果 Map 中。 */
    suspend fun lookupAll(words: Set<String>): Map<String, WordEntry>

    /** 判断单词是否高于学习者的词汇等级（超纲词）。 */
    suspend fun isAboveLevel(word: String, level: VocabularyLevel): Boolean
}

/** 个人生词本：带原句语境与 SM-2 复习状态。 */
interface WordBookRepository {

    /** 观察生词列表流。 */
    fun observeWords(): Flow<List<UserWord>>

    /** 按单词查找生词条目（不存在返回 null）。 */
    suspend fun find(word: String): UserWord?

    /** 收录生词（自动携带原句语境与书名）。 */
    suspend fun addWord(word: String, sentence: String, bookTitle: String): AppResult<UserWord>

    /** 移除生词。 */
    suspend fun removeWord(word: String)

    /** 持久化一次 SM-2 复习的结果。 */
    suspend fun saveReview(word: String, repetitions: Int, easeFactor: Double, intervalDays: Int, dueAt: Long)
}

/** 可选的在线例句翻译（MyMemory）。离线时应用功能不受影响。 */
interface TranslateRepository {

    /** 翻译句子文本；失败返回 Failure（调用方回退为原文展示）。 */
    suspend fun translate(text: String): AppResult<String>
}
