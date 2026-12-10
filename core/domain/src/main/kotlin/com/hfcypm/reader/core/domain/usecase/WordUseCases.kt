/**
 * WordUseCases.kt — 词汇用例层（core:domain）
 *
 * 职责：封装查词、生词收录、SM-2 复习、生词本观察/移除等业务操作，
 * 统一做单词规范化（去标点、转小写）与参数校验。
 * ViewModel 只与这些用例交互，不直接访问仓储。
 */
package com.hfcypm.reader.core.domain.usecase

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.DictionaryRepository
import com.hfcypm.reader.core.domain.repository.WordBookRepository
import com.hfcypm.reader.core.domain.srs.SpacedRepetition
import com.hfcypm.reader.core.model.ReviewGrade
import com.hfcypm.reader.core.model.UserWord
import com.hfcypm.reader.core.model.WordEntry
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** 规范化点击的文本后查词，返回词典词条（未收录返回 Success(null)）。 */
class LookupWordUseCase @Inject constructor(
    private val repository: DictionaryRepository,
) {
    suspend operator fun invoke(raw: String): AppResult<WordEntry?> {
        val word = normalize(raw)
        if (word.isEmpty()) return AppResult.Success(null)
        return repository.lookup(word)
    }

    companion object {
        /** 单词规范化：去首尾空白与常见标点/引号，转小写。 */
        fun normalize(raw: String): String = raw.trim()
            .trim('\"', '\'', '“', '”', '‘', '’', '(', ')', '[', ']', ',', '.', '!', '?', ';', ':', '—', '–', '…')
            .lowercase()
    }
}

/** 收录生词，并自动保存与之关联的原句语境。 */
class AddWordUseCase @Inject constructor(
    private val repository: WordBookRepository,
) {
    suspend operator fun invoke(word: String, sentence: String, bookTitle: String): AppResult<UserWord> {
        val normalized = LookupWordUseCase.normalize(word)
        require(normalized.isNotEmpty()) { "Word must not be blank" }
        return repository.addWord(normalized, sentence.trim(), bookTitle.trim())
    }
}

/** 执行一次 SM-2 复习计算并持久化结果，返回更新后的生词条目。 */
class ReviewWordUseCase @Inject constructor(
    private val repository: WordBookRepository,
) {
    /**
     * 执行一次复习：读取当前 SM-2 状态 → 计算新状态 → 持久化。
     * 单词不在生词本时返回 Failure。
     */
    suspend operator fun invoke(word: String, grade: ReviewGrade, now: Long = System.currentTimeMillis()): AppResult<UserWord> {
        val current = repository.find(word)
            ?: return com.hfcypm.reader.core.common.result.AppResult.Failure(
                com.hfcypm.reader.core.common.result.AppError("NOT_IN_WORD_BOOK", "Word not in word book: $word"),
            )
        val outcome = SpacedRepetition.review(
            repetitions = current.repetitions,
            easeFactor = current.easeFactor,
            intervalDays = current.intervalDays,
            quality = grade.quality,
            now = now,
        )
        repository.saveReview(word, outcome.repetitions, outcome.easeFactor, outcome.intervalDays, outcome.dueAt)
        return AppResult.Success(
            current.copy(
                repetitions = outcome.repetitions,
                easeFactor = outcome.easeFactor,
                intervalDays = outcome.intervalDays,
                dueAt = outcome.dueAt,
            ),
        )
    }
}

/** 观察生词本列表。 */
class ObserveWordBookUseCase @Inject constructor(private val repository: WordBookRepository) {
    operator fun invoke(): Flow<List<UserWord>> = repository.observeWords()
}

/** 从生词本移除单词。 */
class RemoveWordUseCase @Inject constructor(private val repository: WordBookRepository) {
    suspend operator fun invoke(word: String) = repository.removeWord(word)
}
