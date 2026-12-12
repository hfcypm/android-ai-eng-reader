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

    @Test
    fun `chinese text graded by average sentence length`() {
        val easy = "今天天气很好。我们去公园。花开了。小鸟在叫。孩子们跑。妈妈笑了。爸爸回家。小狗跟着。天黑了。我们回家。"
        val hard = "我在年青时候也曾经做过许多梦，后来大半忘却了，但自己也并不以为可惜；" +
            "所谓回忆者，虽说可以使人欢欣，有时也不免使人寂寞，使精神的丝缕还牵着己逝的寂寞的时光。"
        val easyStats = ReadabilityAnalyzer.analyze(easy)
        val hardStats = ReadabilityAnalyzer.analyze(hard)

        assertEquals(DifficultyLevel.ELEMENTARY, easyStats.level)
        assertTrue("长句应比短句难", hardStats.score < easyStats.score)
        assertTrue("中文按字数统计", hardStats.wordCount > 50)
        assertTrue(hardStats.level != DifficultyLevel.ELEMENTARY)
    }
}
