package com.hfcypm.reader.core.reader

/**
 * Word/sentence segmentation helpers for tap-word lookup, graded highlighting
 * and sentence-context capture.
 */
object WordTokenizer {
    private val wordRegex = Regex("[A-Za-z][A-Za-z'’-]*")

    /** All word matches with their ranges inside [text]. */
    fun wordRanges(text: String): List<IntRange> = wordRegex.findAll(text).map { it.range }.toList()

    /**
     * The word containing [offset], or null when the tap missed every word.
     * Expands left/right from the offset to the word boundaries.
     */
    fun wordAt(text: String, offset: Int): String? {
        if (offset < 0 || offset >= text.length) return null
        fun isWordChar(c: Char): Boolean = c.isLetter() || c == '\'' || c == '’' || c == '-'
        if (!isWordChar(text[offset])) return null
        var start = offset
        var end = offset
        while (start >= 0 && isWordChar(text[start])) start--
        while (end < text.length && isWordChar(text[end])) end++
        val word = text.substring(start + 1, end)
        return word.trim('\'', '’', '-').takeIf { it.isNotBlank() }
    }

    /**
     * The sentence containing [offset] (trimmed), used as the memorable context
     * when a word enters the word book. Falls back to a window of ±60 chars.
     */
    fun sentenceAt(text: String, offset: Int): String {
        if (text.isEmpty()) return ""
        val safeOffset = offset.coerceIn(0, text.length - 1)
        var start = safeOffset
        while (start > 0 && text[start - 1] != '.' && text[start - 1] != '!' && text[start - 1] != '?' && text[start - 1] != '\n') start--
        var end = safeOffset
        while (end < text.length && text[end] != '.' && text[end] != '!' && text[end] != '?' && text[end] != '\n') end++
        if (end < text.length) end++
        val sentence = text.substring(start, end).trim()
        return if (sentence.isNotBlank()) sentence else {
            val window = (safeOffset - 60).coerceAtLeast(0)..(safeOffset + 60).coerceAtMost(text.length)
            text.substring(window.first, window.last).trim()
        }
    }

    /** Distinct lowercase words in a text, used for graded highlighting. */
    fun uniqueWords(text: String): Set<String> =
        wordRegex.findAll(text).map { it.value.lowercase() }.toSet()
}
