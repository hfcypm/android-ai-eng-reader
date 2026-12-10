package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.dao.UserWordDao
import com.hfcypm.reader.core.domain.repository.WordBookRepository
import com.hfcypm.reader.core.model.UserWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DefaultWordBookRepository @Inject constructor(
    private val userWordDao: UserWordDao,
) : WordBookRepository {
    override fun observeWords(): Flow<List<UserWord>> =
        userWordDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun find(word: String): UserWord? = userWordDao.get(word)?.toDomain()

    override suspend fun addWord(word: String, sentence: String, bookTitle: String): AppResult<UserWord> {
        val existing = userWordDao.get(word)
        if (existing != null) {
            // Keep the earliest, most memorable context; refresh the book title if missing.
            val merged = existing.copy(
                sentence = existing.sentence.ifBlank { sentence },
                bookTitle = existing.bookTitle.ifBlank { bookTitle },
            )
            userWordDao.upsert(merged)
            return AppResult.Success(merged.toDomain())
        }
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

    override suspend fun removeWord(word: String) {
        userWordDao.delete(word)
    }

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
