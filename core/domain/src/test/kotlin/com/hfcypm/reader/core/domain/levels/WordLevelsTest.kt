/**
 * WordLevelsTest.kt — 词汇等级判定测试
 *
 * 考纲标签/词频回退到等级序值与超纲判定。
 */
package com.hfcypm.reader.core.domain.levels

import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordLevelsTest {
    private fun entry(word: String, tags: String = "", collins: Int = 0, frq: Int = 0) =
        WordEntry(word = word, tags = tags, collins = collins, frq = frq)

    @Test
    fun `tagged words take their lowest exam tier`() {
        assertEquals(1, WordLevels.rankOf(entry("apple", tags = "zk/gk/cet4")))
        assertEquals(3, WordLevels.rankOf(entry("abandon", tags = "cet4/cet6")))
        assertEquals(6, WordLevels.rankOf(entry("zymurgy", tags = "gre")))
    }

    @Test
    fun `untagged words fall back to frequency rank`() {
        assertEquals(3, WordLevels.rankOf(entry("sky", frq = 1200)))
        assertEquals(4, WordLevels.rankOf(entry("harsh", frq = 5000)))
        assertEquals(5, WordLevels.rankOf(entry("albeit", frq = 12000)))
    }

    @Test
    fun `unknown words with no hints count as advanced`() {
        assertEquals(6, WordLevels.rankOf(entry("zzxq")))
    }

    @Test
    fun `above level compares ranks`() {
        val gre = entry("ephemeral", tags = "gre")
        assertTrue(WordLevels.isAboveLevel(gre, VocabularyLevel.CET4))
        assertFalse(WordLevels.isAboveLevel(gre, VocabularyLevel.GRE))
        val basic = entry("book", tags = "zk")
        assertFalse(WordLevels.isAboveLevel(basic, VocabularyLevel.BEGINNER))
        assertTrue(WordLevels.isAboveLevel(basic, VocabularyLevel.HIGH_SCHOOL))
    }
}
