/**
 * DefaultWordBookRepository.kt — 生词本仓储实现（core:data）
 *
 * 职责：实现 [WordBookRepository] 契约——生词的观察、查找、收录、
 * 移除与 SM-2 复习状态持久化。重复收录同一单词时保留最早的原句
 * 语境（最难忘），仅补全缺失的书名。
 */
package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.dao.UserWordDao
import com.hfcypm.reader.core.domain.repository.WordBookRepository
import com.hfcypm.reader.core.model.UserWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 生词本仓储默认实现。 */
class DefaultWordBookRepository @Inject constructor(
    private val userWordDao: UserWordDao,
) : WordBookRepository {

    /** 观察生词列表流。 */
    override fun observeWords(): Flow<List<UserWord>> =
        userWordDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    /** 按单词查找生词。 */
    override suspend fun find(word: String): UserWord? = userWordDao.get(word)?.toDomain()

    /** 收录生词；已存在则合并语境（保留最早原句，补全书名）。 */
    override suspend fun addWord(word: String, sentence: String, bookTitle: String): AppResult<UserWord> {
        val existing = userWordDao.get(word)
        if (existing != null) {
            // 保留最早、最难忘的原句语境；书名缺失时补全。
            val merged = existing.copy(
                sentence = existing.sentence.ifBlank { sentence },
                bookTitle = existing.bookTitle.ifBlank { bookTitle },
            )
            userWordDao.upsert(merged)
            return AppResult.Success(merged.toDomain())
        }
        // 新词条目：立即到期，可马上开始复习
        val entry = UserWord(
            word = word,
            sentence = sentence,
            bookTitle = bookTitle,
            addedAt = System.currentTimeMillis(),
            repetitions = 0,
            easeFactor = com.hfcypm.reader.core.domain.srs.SpacedRepetition.DEFAULT_EASE,
            intervalDays = 0,
            dueAt = System.currentTimeMillis(),
        )
        userWordDao.upsert(entry.toEntity())
        return AppResult.Success(entry)
    }

    /** 移除生词。 */
    override suspend fun removeWord(word: String) {
        userWordDao.delete(word)
    }

    /** 持久化一次 SM-2 复习结果。 */
    override suspend fun saveReview(
        word: String,
        repetitions: Int,
        easeFactor: Double,
        intervalDays: Int,
        dueAt: Long,
    ) {
        userWordDao.updateReview(word, repetitions, easeFactor, intervalDays, dueAt)
    }
}
