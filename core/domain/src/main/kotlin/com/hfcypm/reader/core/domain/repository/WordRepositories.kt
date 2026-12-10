package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.model.UserWord
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import kotlinx.coroutines.flow.Flow

/** Bundled offline dictionary (ECDICT-derived). */
interface DictionaryRepository {
    suspend fun lookup(word: String): AppResult<WordEntry?>

    /** Batch lookup used by graded highlighting; missing words are absent from the map. */
    suspend fun lookupAll(words: Set<String>): Map<String, WordEntry>

    /** True when the word sits above the learner's vocabulary level. */
    suspend fun isAboveLevel(word: String, level: VocabularyLevel): Boolean
}

/** Personal word book with sentence context and SM-2 review state. */
interface WordBookRepository {
    fun observeWords(): Flow<List<UserWord>>
    suspend fun find(word: String): UserWord?
    suspend fun addWord(word: String, sentence: String, bookTitle: String): AppResult<UserWord>
    suspend fun removeWord(word: String)

    /** Persists the SM-2 outcome of one review. */
    suspend fun saveReview(word: String, repetitions: Int, easeFactor: Double, intervalDays: Int, dueAt: Long)
}

/** Optional online sentence translation (MyMemory). The app stays fully usable offline. */
interface TranslateRepository {
    suspend fun translate(text: String): AppResult<String>
}
