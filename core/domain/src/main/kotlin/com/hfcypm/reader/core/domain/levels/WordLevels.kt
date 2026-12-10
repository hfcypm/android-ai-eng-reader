package com.hfcypm.reader.core.domain.levels

import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry

/**
 * Turns ECDICT exam tags and frequency hints into a vocabulary rank so the
 * reader can decide whether a word is "above level" for the current learner.
 */
object WordLevels {
    private val TAG_RANK: Map<String, Int> = mapOf(
        "zk" to 1,
        "gk" to 2,
        "cet4" to 3,
        "ky" to 4,
        "cet6" to 4,
        "toefl" to 5,
        "ielts" to 5,
        "gre" to 6,
    )

    private val LEVEL_RANK: Map<VocabularyLevel, Int> = mapOf(
        VocabularyLevel.BEGINNER to 1,
        VocabularyLevel.HIGH_SCHOOL to 2,
        VocabularyLevel.CET4 to 3,
        VocabularyLevel.CET6 to 4,
        VocabularyLevel.IELTS_TOEFL to 5,
        VocabularyLevel.GRE to 6,
    )

    fun rankOf(level: VocabularyLevel): Int = LEVEL_RANK.getValue(level)

    /** The lowest exam tier the word belongs to; unknown words fall back to frequency hints. */
    fun rankOf(entry: WordEntry): Int {
        val tagRanks = entry.tags
            .split('/', ' ', ',')
            .mapNotNull { TAG_RANK[it.trim().lowercase()] }
        if (tagRanks.isNotEmpty()) return tagRanks.min()
        // Untagged words: frequent words are easier. ECDICT `frq` is a frequency
        // rank (smaller = more frequent); 0 means unknown.
        return when {
            entry.frq in 1..3000 -> 3
            entry.frq in 3001..8000 -> 4
            entry.frq in 8001..20000 -> 5
            entry.frq > 20000 -> 6
            entry.collins >= 4 -> 3
            entry.collins >= 3 -> 4
            entry.collins >= 2 -> 5
            else -> 6
        }
    }

    fun isAboveLevel(entry: WordEntry, level: VocabularyLevel): Boolean =
        rankOf(entry) > rankOf(level)
}
