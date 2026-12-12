/**
 * BackScaleMathsTest.kt — 交互式返回缩放映射测试
 *
 * 验证手势进度 → 页面缩放/位移的纯函数映射（X 平台式返回交互）。
 */
package com.hfcypm.reader.core.designsystem.view

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackScaleMathsTest {
    private val maths = InteractiveBackCloseDelegate.BackScaleMaths

    @Test
    fun `scale follows progress from full size to min scale`() {
        assertThat(maths.scaleFor(0f)).isEqualTo(1f)
        assertThat(maths.scaleFor(1f)).isWithin(1e-4f).of(InteractiveBackCloseDelegate.BackScaleMaths.MIN_SCALE)
        val half = maths.scaleFor(0.5f)
        assertThat(half).isLessThan(1f)
        assertThat(half).isGreaterThan(InteractiveBackCloseDelegate.BackScaleMaths.MIN_SCALE)
    }

    @Test
    fun `scale clamps out-of-range progress`() {
        assertThat(maths.scaleFor(-0.3f)).isEqualTo(1f)
        assertThat(maths.scaleFor(1.7f)).isWithin(1e-4f).of(InteractiveBackCloseDelegate.BackScaleMaths.MIN_SCALE)
    }

    @Test
    fun `translation follows swipe direction`() {
        val fromLeft = maths.translationFor(1f, 1000f, fromRightEdge = false)
        val fromRight = maths.translationFor(1f, 1000f, fromRightEdge = true)
        assertThat(fromLeft).isGreaterThan(0f)
        assertThat(fromRight).isLessThan(0f)
        assertThat(maths.translationFor(0f, 1000f, fromRightEdge = false)).isEqualTo(0f)
    }
}
