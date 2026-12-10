package com.hfcypm.reader.core.domain.srs

import kotlin.math.roundToInt

/**
 * SM-2 spaced repetition (SuperMemo 2). Pure math so it stays testable and
 * storage-agnostic; persistence lives behind `WordBookRepository`.
 */
object SpacedRepetition {
    const val DEFAULT_EASE = 2.5
    const val MIN_EASE = 1.3

    data class Outcome(
        val repetitions: Int,
        val easeFactor: Double,
        val intervalDays: Int,
        val dueAt: Long,
    )

    /**
     * @param quality 1 = again, 3 = hard, 4 = good, 5 = easy (SM-2 scale).
     */
    fun review(
        repetitions: Int,
        easeFactor: Double,
        intervalDays: Int,
        quality: Int,
        now: Long,
    ): Outcome {
        require(quality in 0..5) { "quality must be within 0..5" }
        val dayMs = 24L * 60 * 60 * 1000
        if (quality < 3) {
            return Outcome(
                repetitions = 0,
                easeFactor = easeFactor,
                intervalDays = 1,
                dueAt = now + dayMs,
            )
        }
        val reps = repetitions + 1
        val interval = when (reps) {
            1 -> 1
            2 -> 6
            else -> (intervalDays * easeFactor).roundToInt().coerceAtLeast(1)
        }
        val delta = 0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02)
        val ef = (easeFactor + delta).coerceAtLeast(MIN_EASE)
        return Outcome(
            repetitions = reps,
            easeFactor = ef,
            intervalDays = interval,
            dueAt = now + interval * dayMs,
        )
    }

    fun isDue(dueAt: Long, now: Long): Boolean = dueAt <= now
}
