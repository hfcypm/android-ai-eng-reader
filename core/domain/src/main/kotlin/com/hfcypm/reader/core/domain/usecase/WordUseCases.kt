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

/** Normalizes tapped text and answers with a dictionary entry. */
class LookupWordUseCase @Inject constructor(
    private val repository: DictionaryRepository,
) {
    suspend operator fun invoke(raw: String): AppResult<WordEntry?> {
        val word = normalize(raw)
        if (word.isEmpty()) return AppResult.Success(null)
        return repository.lookup(word)
    }

    companion object {
        fun normalize(raw: String): String = raw.trim()
            .trim('\"', '\'', '“', '”', '‘', '’', '(', ')', '[', ']', ',', '.', '!', '?', ';', ':', '—', '–', '…')
            .lowercase()
    }
}

/** Saves a word with the sentence the learner met it in. */
class AddWordUseCase @Inject constructor(
    private val repository: WordBookRepository,
) {
    suspend operator fun invoke(word: String, sentence: String, bookTitle: String): AppResult<UserWord> {
        val normalized = LookupWordUseCase.normalize(word)
        require(normalized.isNotEmpty()) { "Word must not be blank" }
        return repository.addWord(normalized, sentence.trim(), bookTitle.trim())
    }
}

/** Runs one SM-2 review and persists the outcome. */
class ReviewWordUseCase @Inject constructor(
    private val repository: WordBookRepository,
) {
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

class ObserveWordBookUseCase @Inject constructor(private val repository: WordBookRepository) {
    operator fun invoke(): Flow<List<UserWord>> = repository.observeWords()
}

class RemoveWordUseCase @Inject constructor(private val repository: WordBookRepository) {
    suspend operator fun invoke(word: String) = repository.removeWord(word)
}
