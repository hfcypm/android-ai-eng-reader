/**
 * SpacedRepetitionTest.kt — SM-2 间隔重复算法测试
 *
 * 复习次数/易度系数/间隔与到期计算。
 */
package com.hfcypm.reader.core.domain.srs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {
    private val dayMs = 24L * 60 * 60 * 1000

    @Test
    fun `first good review schedules tomorrow`() {
        val out = SpacedRepetition.review(0, SpacedRepetition.DEFAULT_EASE, 0, 4, now = 0L)
        assertEquals(1, out.repetitions)
        assertEquals(1, out.intervalDays)
        assertEquals(dayMs, out.dueAt)
    }

    @Test
    fun `second good review schedules in six days`() {
        val out = SpacedRepetition.review(1, SpacedRepetition.DEFAULT_EASE, 1, 4, now = 0L)
        assertEquals(2, out.repetitions)
        assertEquals(6, out.intervalDays)
    }

    @Test
    fun `later reviews multiply interval by ease factor`() {
        val out = SpacedRepetition.review(2, 2.5, 6, 4, now = 0L)
        assertEquals(3, out.repetitions)
        assertEquals(15, out.intervalDays)
    }

    @Test
    fun `failing a word resets repetitions and schedules tomorrow`() {
        val out = SpacedRepetition.review(5, 2.5, 30, 1, now = 0L)
        assertEquals(0, out.repetitions)
        assertEquals(1, out.intervalDays)
        assertEquals(dayMs, out.dueAt)
    }

    @Test
    fun `ease factor never drops below 1_3`() {
        var ef = SpacedRepetition.DEFAULT_EASE
        var reps = 0
        var interval = 0
        repeat(20) {
            val out = SpacedRepetition.review(reps, ef, interval, quality = 3, now = 0L)
            reps = out.repetitions
            ef = out.easeFactor
            interval = out.intervalDays
        }
        assertTrue(ef >= SpacedRepetition.MIN_EASE)
    }

    @Test
    fun `easy grade grows ease faster than good`() {
        val good = SpacedRepetition.review(2, 2.5, 6, 4, now = 0L)
        val easy = SpacedRepetition.review(2, 2.5, 6, 5, now = 0L)
        assertTrue(easy.easeFactor > good.easeFactor)
    }

    @Test
    fun `due check`() {
        assertTrue(SpacedRepetition.isDue(dueAt = 100L, now = 100L))
        assertFalse(SpacedRepetition.isDue(dueAt = 200L, now = 100L))
    }
}
