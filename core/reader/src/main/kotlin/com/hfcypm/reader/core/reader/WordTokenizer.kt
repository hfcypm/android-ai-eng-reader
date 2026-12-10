/**
 * WordTokenizer.kt — 单词/句子切分工具（core:reader）
 *
 * 职责：为点词查词、生词透视高亮、原句语境捕获提供文本切分：
 * 词区间枚举、点击偏移定位单词/整句、去重词表。
 */
package com.hfcypm.reader.core.reader

/**
 * 点词查词、分级高亮与原句语境捕获所需的单词/句子切分工具。
 */
object WordTokenizer {

    /** 英文单词正则（允许撇号/连字符，如 it's、well-known）。 */
    private val wordRegex = Regex("[A-Za-z][A-Za-z'’-]*")

    /** 文本中所有单词的匹配区间（供渲染层高亮用）。 */
    fun wordRanges(text: String): List<IntRange> = wordRegex.findAll(text).map { it.range }.toList()

    /**
     * 返回 [offset] 所在的单词；点偏没命中任何单词时返回 null。
     * 从点击位置向左右扩展到词边界。
     */
    fun wordAt(text: String, offset: Int): String? {
        if (offset < 0 || offset >= text.length) return null

        // 词内字符：字母、撇号、连字符
        fun isWordChar(c: Char): Boolean = c.isLetter() || c == '\'' || c == '’' || c == '-'
        if (!isWordChar(text[offset])) return null
        var start = offset
        var end = offset
        while (start >= 0 && isWordChar(text[start])) start--
        while (end < text.length && isWordChar(text[end])) end++
        val word = text.substring(start + 1, end)
        // 去掉首尾的撇号/连字符（如 'twas- 之类的边界情形）
        return word.trim('\'', '’', '-').takeIf { it.isNotBlank() }
    }

    /**
     * 返回 [offset] 所在的整句（已 trim），作为收录生词时的原句语境。
     * 找不到句末边界时回退为 ±60 字符窗口。
     */
    fun sentenceAt(text: String, offset: Int): String {
        if (text.isEmpty()) return ""
        val safeOffset = offset.coerceIn(0, text.length - 1)
        // 向左找句首（句末标点或换行之后）
        var start = safeOffset
        while (start > 0 && text[start - 1] != '.' && text[start - 1] != '!' && text[start - 1] != '?' && text[start - 1] != '\n') start--
        // 向右找句末（句末标点或换行）
        var end = safeOffset
        while (end < text.length && text[end] != '.' && text[end] != '!' && text[end] != '?' && text[end] != '\n') end++
        if (end < text.length) end++
        val sentence = text.substring(start, end).trim()
        return if (sentence.isNotBlank()) sentence else {
            // 无句末边界：取 ±60 字符窗口兜底
            val window = (safeOffset - 60).coerceAtLeast(0)..(safeOffset + 60).coerceAtMost(text.length)
            text.substring(window.first, window.last).trim()
        }
    }

    /** 文本中去重的小写单词集合（供生词透视批量查词）。 */
    fun uniqueWords(text: String): Set<String> =
        wordRegex.findAll(text).map { it.value.lowercase() }.toSet()
}
