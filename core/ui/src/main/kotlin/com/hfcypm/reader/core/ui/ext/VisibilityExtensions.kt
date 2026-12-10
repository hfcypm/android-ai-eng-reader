/**
 * VisibilityExtensions.kt — 空态显隐动画扩展（core:ui）
 *
 * 职责：[View.showEmptyState] 只对"进入空态"做轻量入场动画，
 * 并尊重系统动画缩放设置（关闭动画时直接显隐）。
 */
package com.hfcypm.reader.core.ui.ext

import android.animation.ValueAnimator
import android.view.View
import androidx.core.view.isVisible

/** 仅对"进入空态"做入场动画；退出直接隐藏；尊重系统动画缩放。 */
fun View.showEmptyState(show: Boolean) {
    if (isVisible == show) return
    animate().cancel()
    if (!show) {
        // 退出空态：直接隐藏并复位变换
        isVisible = false
        alpha = 1f
        translationY = 0f
        return
    }
    isVisible = true
    if (!ValueAnimator.areAnimatorsEnabled()) {
        // 系统关闭动画：直接显示
        alpha = 1f
        translationY = 0f
        return
    }
    // 入场：淡入 + 上移 8dp
    alpha = 0f
    translationY = 8f * resources.displayMetrics.density
    animate().alpha(1f).translationY(0f).setDuration(200).start()
}
