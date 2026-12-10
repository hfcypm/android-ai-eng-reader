/**
 * ReadabilityAnalyzerTest.kt — 可读性分级测试
 *
 * Flesch 分值、难度分级与音节估算。
 */
package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.model.DifficultyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadabilityAnalyzerTest {
    @Test
    fun `children text grades as elementary`() {
        val text = "The cat sat on the mat. The dog ran to the sun. I can see a big red ball. " +
            "We play in the park all day. The sun is hot and the sky is blue."
        val stats = ReadabilityAnalyzer.analyze(text)
        assertEquals(DifficultyLevel.ELEMENTARY, stats.level)
        assertTrue(stats.score > 80)
    }

    @Test
    fun `literary prose grades harder than children text`() {
        val easy = ReadabilityAnalyzer.analyze("The cat sat on the mat. The dog ran fast.")
        val hard = ReadabilityAnalyzer.analyze(
            "It was the best of times, it was the worst of times, it was the age of wisdom, " +
                "it was the age of foolishness, it was the epoch of belief, it was the epoch of incredulity.",
        )
        assertTrue(hard.score < easy.score)
    }

    @Test
    fun `syllable heuristic counts common words`() {
        assertEquals(1, ReadabilityAnalyzer.countSyllables("cat"))
        assertEquals(2, ReadabilityAnalyzer.countSyllables("reading"))
        assertEquals(3, ReadabilityAnalyzer.countSyllables("beautiful"))
        assertEquals(2, ReadabilityAnalyzer.countSyllables("table"))
        assertEquals(3, ReadabilityAnalyzer.countSyllables("computer"))
        assertEquals(2, ReadabilityAnalyzer.countSyllables("happy"))
    }

    @Test
    fun `lexile estimate stays in bounds`() {
        assertTrue(ReadabilityAnalyzer.estimateLexile(100.0) in 200..1800)
        assertTrue(ReadabilityAnalyzer.estimateLexile(-50.0) in 200..1800)
    }

    @Test
    fun `empty text is safe`() {
        val stats = ReadabilityAnalyzer.analyze("")
        assertEquals(0, stats.wordCount)
        assertEquals(DifficultyLevel.ELEMENTARY, stats.level)
    }
}
