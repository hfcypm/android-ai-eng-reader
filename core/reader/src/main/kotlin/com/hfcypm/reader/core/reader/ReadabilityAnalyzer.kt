package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.model.DifficultyLevel

/**
 * Client-side Flesch-Kincaid readability grading. Runs fully offline on the
 * device when a book is imported or downloaded.
 */
object ReadabilityAnalyzer {
    data class Stats(
        val score: Double,
        val level: DifficultyLevel,
        val wordCount: Int,
        val sentenceCount: Int,
        val syllableCount: Int,
        val estimatedLexile: Int,
    )

    private val sentenceEnd = Regex("[.!?…]+[\\\"'”’)]*")
    private val wordRegex = Regex("[A-Za-z][A-Za-z'’-]*")

    fun analyze(text: String): Stats {
        val words = wordRegex.findAll(text).map { it.value }.toList()
        val sentences = sentenceEnd.findAll(text).count().coerceAtLeast(1)
        val wordCount = words.size
        if (wordCount == 0) {
            return Stats(0.0, DifficultyLevel.ELEMENTARY, 0, sentences, 0, 0)
        }
        val syllables = words.sumOf { countSyllables(it) }
        val score = 206.835 - 1.015 * (wordCount.toDouble() / sentences) - 84.6 * (syllables.toDouble() / wordCount)
        val level = when {
            score > 80 -> DifficultyLevel.ELEMENTARY
            score > 60 -> DifficultyLevel.INTERMEDIATE
            score > 50 -> DifficultyLevel.UPPER_INTERMEDIATE
            else -> DifficultyLevel.ADVANCED
        }
        return Stats(
            score = score,
            level = level,
            wordCount = wordCount,
            sentenceCount = sentences,
            syllableCount = syllables,
            estimatedLexile = estimateLexile(score),
        )
    }

    /** Rough Lexile mapping from Flesch Reading Ease (linear approximation). */
    fun estimateLexile(score: Double): Int = ((206.835 - score) * 12.0 + 400).toInt().coerceIn(200, 1800)

    /** Vowel-group heuristic (classic syllable counting with silent-e stripping). */
    fun countSyllables(word: String): Int {
        var w = word.lowercase().trim()
        if (w.isEmpty()) return 0
        if (w.length <= 3) return 1
        w = w.replace(Regex("(?:[^laeiouy]es|ed|[^laeiouy]e)$"), "")
        w = w.replace(Regex("^y"), "")
        val groups = Regex("[aeiouy]+").findAll(w).count()
        return groups.coerceAtLeast(1)
    }
}
