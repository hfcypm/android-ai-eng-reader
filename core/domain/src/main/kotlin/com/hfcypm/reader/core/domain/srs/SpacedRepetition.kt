/**
 * SpacedRepetition.kt — SM-2 间隔重复算法（core:domain）
 *
 * 职责：实现 SuperMemo 2（SM-2）翻卡复习的纯数学计算：
 * 根据评分更新复习次数、易度系数、间隔天数与下次到期时间。
 * 纯函数、无存储依赖，持久化由 WordBookRepository 完成，便于单元测试。
 */
package com.hfcypm.reader.core.domain.srs

import kotlin.math.roundToInt

/**
 * SM-2 间隔重复（SuperMemo 2）。纯数学实现，与存储无关；
 * 持久化放在 `WordBookRepository` 之后。
 */
object SpacedRepetition {

    /** 默认易度系数。 */
    const val DEFAULT_EASE = 2.5

    /** 易度系数下限（防止间隔增长失控）。 */
    const val MIN_EASE = 1.3

    /**
     * 一次复习计算的输出。
     *
     * @param repetitions 更新后的累计复习次数
     * @param easeFactor 更新后的易度系数
     * @param intervalDays 下次复习间隔（天）
     * @param dueAt 下次到期时间戳（毫秒）
     */
    data class Outcome(
        val repetitions: Int,
        val easeFactor: Double,
        val intervalDays: Int,
        val dueAt: Long,
    )

    /**
     * 执行一次复习计算。
     *
     * @param quality 评分档：1 = 忘记，3 = 困难，4 = 良好，5 = 轻松（SM-2 0-5 分制）
     * @param repetitions 此前累计复习次数
     * @param easeFactor 此前易度系数
     * @param intervalDays 此前复习间隔（天）
     * @param now 当前时间戳（毫秒）
     */
    fun review(
        repetitions: Int,
        easeFactor: Double,
        intervalDays: Int,
        quality: Int,
        now: Long,
    ): Outcome {
        require(quality in 0..5) { "quality must be within 0..5" }
        val dayMs = 24L * 60 * 60 * 1000 // 一天的毫秒数
        if (quality < 3) {
            // 评分低于 3（忘记）：重置复习进度，1 天后再来
            return Outcome(
                repetitions = 0,
                easeFactor = easeFactor,
                intervalDays = 1,
                dueAt = now + dayMs,
            )
        }
        val reps = repetitions + 1
        // SM-2 间隔序列：第 1 次 1 天，第 2 次 6 天，之后按易度系数递增
        val interval = when (reps) {
            1 -> 1
            2 -> 6
            else -> (intervalDays * easeFactor).roundToInt().coerceAtLeast(1)
        }
        // 易度系数增量：评分越高增幅越大（标准 SM-2 公式）
        val delta = 0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02)
        val ef = (easeFactor + delta).coerceAtLeast(MIN_EASE)
        return Outcome(
            repetitions = reps,
            easeFactor = ef,
            intervalDays = interval,
            dueAt = now + interval * dayMs,
        )
    }

    /** 卡片是否到期（到期时间不晚于当前时间）。 */
    fun isDue(dueAt: Long, now: Long): Boolean = dueAt <= now
}
