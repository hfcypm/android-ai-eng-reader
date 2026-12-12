/**
 * Words.kt — 词汇领域模型（core:model）
 *
 * 职责：定义词典词条（ECDICT 精简库）、考试标签映射、
 * 用户词汇等级、SM-2 复习评分档，以及生词本条目模型。
 */
package com.hfcypm.reader.core.model

/** 词典词条：来自内置 ECDICT 精简词库（word_dict.db）的一条记录。 */
data class WordEntry(
    val word: String,          // 单词本身
    val phonetic: String = "", // 音标
    val translation: String = "", // 中文释义（精简格式）
    val definition: String = "",  // 英文释义
    val tags: String = "",     // 考纲标签，如 zk/gk/cet4/cet6/toefl
    val collins: Int = 0,      // 柯林斯词频星级 0-5
    val frq: Int = 0,          // 常用度（越小越常用）
    val exchange: String = "", // 词形变化串（时态/复数等）
)

/** ECDICT 考纲标签到用户可读文案的映射工具。 */
object ExamTags {

    /** 标签 → 展示名 映射表。 */
    val labels: Map<String, String> = mapOf(
        "zk" to "中考",
        "gk" to "高考",
        "ky" to "考研",
        "cet4" to "CET-4",
        "cet6" to "CET-6",
        "toefl" to "TOEFL",
        "ielts" to "IELTS",
        "gre" to "GRE",
        "oxford" to "牛津",
        "collins" to "柯林斯",
    )

    /** 把原始 tags 串按分隔符拆开并转为展示名列表（未知标签原样大写）。 */
    fun labelsOf(tags: String): List<String> = tags
        .split('/', ' ', ',')
        .filter { it.isNotBlank() }
        .map { labels[it.lowercase()] ?: it.uppercase() }
}

/** 用户自报的词汇等级；驱动"生词透视"的超纲词高亮。 */
enum class VocabularyLevel {
    BEGINNER,     // 入门
    HIGH_SCHOOL,  // 高中
    CET4,         // 大学四级
    CET6,         // 大学六级
    IELTS_TOEFL,  // 雅思/托福
    GRE,          // GRE
}

/** SM-2 翻卡复习的评分档（quality 映射到 SM-2 算法的 0-5 分）。 */
enum class ReviewGrade(val quality: Int) {
    AGAIN(1),  // 忘记
    HARD(3),   // 困难
    GOOD(4),   // 良好
    EASY(5),   // 轻松
}

/** 生词本条目：单词 + 原句语境 + SM-2 复习状态。 */
data class UserWord(
    val word: String,
    val sentence: String = "",   // 收录时的原句语境
    val bookTitle: String = "",  // 语境来源书名
    val addedAt: Long = 0L,      // 收录时间戳
    val repetitions: Int = 0,    // SM-2 复习次数
    val easeFactor: Double = 2.5, // SM-2 易度系数
    val intervalDays: Int = 0,   // 当前复习间隔（天）
    val dueAt: Long = 0L,        // 下次复习到期时间戳
)
