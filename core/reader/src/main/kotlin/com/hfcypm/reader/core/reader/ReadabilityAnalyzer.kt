/**
 * ReadabilityAnalyzer.kt — Flesch-Kincaid 可读性分级（core:reader）
 *
 * 职责：客户端离线计算英文文本的 Flesch Reading Ease 分值，
 * 并映射为四档难度（入门 >80 / 中级 >60 / 中高级 >50 / 高级其余）。
 * 书籍导入/下载时即完成分级，零网络流量。
 */
package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.model.DifficultyLevel

/**
 * 客户端 Flesch-Kincaid 可读性分级。导入/下载书籍时在设备上
 * 完全离线运行。
 */
object ReadabilityAnalyzer {

    /**
     * 一次分析的输出统计。
     *
     * @param score Flesch Reading Ease 分值（越高越易读）
     * @param level 难度分级
     * @param wordCount 单词数
     * @param sentenceCount 句子数
     * @param syllableCount 音节总数
     * @param estimatedLexile 蓝思值估算（线性近似）
     */
    data class Stats(
        val score: Double,
        val level: DifficultyLevel,
        val wordCount: Int,
        val sentenceCount: Int,
        val syllableCount: Int,
        val estimatedLexile: Int,
    )

    /** 句末标点（含可选的收尾引号/括号）。 */
    private val sentenceEnd = Regex("[.!?…]+[\\\"'”’)]*")

    /** 英文单词匹配（允许撇号/连字符，如 it's、well-known）。 */
    private val wordRegex = Regex("[A-Za-z][A-Za-z'’-]*")

    /** 中文句末标点（含可选的收尾引号/括号）。 */
    private val chineseSentenceEnd = Regex("[。！？…]+[”’』」）)]*")

    /**
     * 分析文本可读性：
     * score = 206.835 - 1.015 × (词数/句数) - 84.6 × (音节数/词数)
     */
    fun analyze(text: String): Stats {
        // 中文文本走"平均句长"启发式：Flesch 音节公式只适用拉丁字母文字，
        // 纯中文套公式会把《狂人日记》误判为入门读物。
        val cjkCount = text.count { it.code in 0x4E00..0x9FFF }
        if (cjkCount >= 30) {
            val latinCount = text.count { it.isLetter() && it.code < 0x3000 }
            if (cjkCount > latinCount) return analyzeChinese(text, cjkCount)
        }
        val words = wordRegex.findAll(text).map { it.value }.toList()
        val sentences = sentenceEnd.findAll(text).count().coerceAtLeast(1)
        val wordCount = words.size
        if (wordCount == 0) {
            return Stats(0.0, DifficultyLevel.ELEMENTARY, 0, sentences, 0, 0)
        }
        val syllables = words.sumOf { countSyllables(it) }
        val score = 206.835 - 1.015 * (wordCount.toDouble() / sentences) - 84.6 * (syllables.toDouble() / wordCount)
        // Flesch 分值 → 四档难度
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

    /** 由 Flesch 分值粗略估算蓝思值（线性近似，钳制 200-1800）。 */
    fun estimateLexile(score: Double): Int = ((206.835 - score) * 12.0 + 400).toInt().coerceIn(200, 1800)

    /**
     * 中文可读性启发式：以平均句长（字/句）估难度。
     * 白话文学多为 15~35 字/句；≤12 字/句近似入门读物（儿童文学/诗歌）。
     * 分值沿用 0-100 刻度，便于与英文共用展示与存储逻辑。
     */
    private fun analyzeChinese(text: String, cjkCount: Int): Stats {
        val sentences = chineseSentenceEnd.findAll(text).count().coerceAtLeast(1)
        val avgSentence = cjkCount.toDouble() / sentences
        val level = when {
            avgSentence <= 12.0 -> DifficultyLevel.ELEMENTARY
            avgSentence <= 20.0 -> DifficultyLevel.INTERMEDIATE
            avgSentence <= 28.0 -> DifficultyLevel.UPPER_INTERMEDIATE
            else -> DifficultyLevel.ADVANCED
        }
        val score = (100.0 - avgSentence * 2.5).coerceIn(0.0, 100.0)
        return Stats(
            score = score,
            level = level,
            wordCount = cjkCount,
            sentenceCount = sentences,
            syllableCount = cjkCount,
            estimatedLexile = estimateLexile(score),
        )
    }

    /** 元音组启发式音节计数（经典算法：剥离词尾不发音 e 等）。 */
    fun countSyllables(word: String): Int {
        var w = word.lowercase().trim()
        if (w.isEmpty()) return 0
        if (w.length <= 3) return 1
        // 去掉词尾 -es/-ed/不发音的 -e
        w = w.replace(Regex("(?:[^laeiouy]es|ed|[^laeiouy]e)$"), "")
        // 开头 y 当辅音处理
        w = w.replace(Regex("^y"), "")
        val groups = Regex("[aeiouy]+").findAll(w).count()
        return groups.coerceAtLeast(1)
    }
}
