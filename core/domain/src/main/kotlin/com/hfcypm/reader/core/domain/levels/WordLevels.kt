/**
 * WordLevels.kt — 词汇等级判定（core:domain）
 *
 * 职责：把 ECDICT 的考纲标签（zk/gk/cet4/cet6/toefl/gre 等）与词频
 * 提示换算成统一的词汇等级排序值，供阅读器判断某词是否对当前
 * 学习者"超纲"（生词透视的虚线/浅灰高亮依据）。
 */
package com.hfcypm.reader.core.domain.levels

import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry

/**
 * 将 ECDICT 考纲标签与词频提示映射为词汇等级序值，
 * 供阅读器判断单词是否"超纲"。
 */
object WordLevels {

    /** 考纲标签 → 等级序值（1 入门 … 6 GRE）。 */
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

    /** 用户自报词汇等级 → 等级序值。 */
    private val LEVEL_RANK: Map<VocabularyLevel, Int> = mapOf(
        VocabularyLevel.BEGINNER to 1,
        VocabularyLevel.HIGH_SCHOOL to 2,
        VocabularyLevel.CET4 to 3,
        VocabularyLevel.CET6 to 4,
        VocabularyLevel.IELTS_TOEFL to 5,
        VocabularyLevel.GRE to 6,
    )

    /** 取词汇等级的序值。 */
    fun rankOf(level: VocabularyLevel): Int = LEVEL_RANK.getValue(level)

    /** 单词所属的最低考纲档位；无标签词回退用词频提示估算难度。 */
    fun rankOf(entry: WordEntry): Int {
        val tagRanks = entry.tags
            .split('/', ' ', ',')
            .mapNotNull { TAG_RANK[it.trim().lowercase()] }
        if (tagRanks.isNotEmpty()) return tagRanks.min()
        // 无考纲标签的词：越常用越简单。ECDICT 的 frq 是词频排名
        //（数值越小越常用），0 表示未知。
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

    /** 单词等级是否高于学习者自报等级（即"超纲"）。 */
    fun isAboveLevel(entry: WordEntry, level: VocabularyLevel): Boolean =
        rankOf(entry) > rankOf(level)
}
