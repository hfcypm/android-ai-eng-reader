/**
 * WordTokenizerTest.kt — 分词工具测试
 *
 * 词区间、点词定位与原句捕获。
 */
package com.hfcypm.reader.core.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordTokenizerTest {
    @Test
    fun `wordAt expands to word boundaries`() {
        val text = "It was the best of times."
        assertEquals("best", WordTokenizer.wordAt(text, 13))
        assertEquals("best", WordTokenizer.wordAt(text, 11))
        assertEquals("times", WordTokenizer.wordAt(text, 23))
    }

    @Test
    fun `wordAt misses punctuation and blank space`() {
        assertNull(WordTokenizer.wordAt("a, b", 1))
        assertNull(WordTokenizer.wordAt("a, b", 2))
    }

    @Test
    fun `wordAt handles apostrophes`() {
        assertEquals("don't", WordTokenizer.wordAt("I don't know", 4))
    }

    @Test
    fun `sentenceAt returns the surrounding sentence`() {
        val text = "It was the best of times. It was the worst of times."
        assertEquals("It was the best of times.", WordTokenizer.sentenceAt(text, 13))
        assertEquals("It was the worst of times.", WordTokenizer.sentenceAt(text, 40))
    }

    @Test
    fun `sentenceAt tolerates offsets out of range`() {
        val text = "One sentence here."
        assertEquals("One sentence here.", WordTokenizer.sentenceAt(text, 999))
        assertEquals("One sentence here.", WordTokenizer.sentenceAt(text, -5))
    }

    @Test
    fun `uniqueWords lowercases and dedupes`() {
        assertEquals(setOf("the", "cat", "sat"), WordTokenizer.uniqueWords("The cat sat. the CAT."))
    }
}
