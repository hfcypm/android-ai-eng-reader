/**
 * InteractiveBackCloseDelegate.kt — 交互式返回缩放关闭（core:designsystem）
 *
 * 职责：监听系统返回（含 Android 13+ 预测式返回手势进度），手势推进时
 * 页面跟随手指缩放到 [BackScaleMaths.MIN_SCALE] 一个比例（X 平台同款交互），
 * 手指松开提交时淡出并关闭页面；手势取消时弹簧回弹。
 *
 * 用法（在目标 Activity 的 onCreate 中）：
 *   val backClose = InteractiveBackCloseDelegate(this, pageRoot) { finish() }
 *   backClose.install()
 * 旧系统/返回按钮（无手势进度）走同一套缩放动画后关闭，观感一致。
 */
package com.hfcypm.reader.core.designsystem.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.graphics.Outline
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * 交互式返回缩放关闭委托。
 *
 * @param activity 宿主 Activity（注册返回回调、取内容根）
 * @param page 要缩放的页面根视图；null 表示取 Activity 内容根
 * @param onClose 关闭动作（默认 finish()）
 */
class InteractiveBackCloseDelegate(
    private val activity: ComponentActivity,
    private val page: View = activity.findViewById<ViewGroup>(android.R.id.content),
    private val onClose: () -> Unit = { activity.finish() },
) {

    /** 手势进度 → 页面缩放的纯映射（抽出便于单测）。 */
    internal object BackScaleMaths {
        /** 手势拉满时页面缩到的比例（X 平台观感）。 */
        const val MIN_SCALE = 0.88f

        /** 进度 → 缩放值（0 进度 = 原大，钳制在 [MIN_SCALE,1]）。 */
        fun scaleFor(progress: Float): Float {
            val p = progress.coerceIn(0f, 1f)
            return 1f - p * (1f - MIN_SCALE)
        }

        /** 进度 + 手势边 → 横向位移（页面随手指往滑动方向让位）。 */
        fun translationFor(progress: Float, pageWidth: Float, fromRightEdge: Boolean): Float {
            val p = progress.coerceIn(0f, 1f)
            val direction = if (fromRightEdge) -1f else 1f
            return direction * p * pageWidth * 0.06f
        }
    }

    /** 手势中：圆角随进度生长的裁剪轮廓。 */
    private var cornerRadius = 0f
    private val cornerProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, cornerRadius)
        }
    }

    /** 处理系统返回：手势跟随、松手关闭、取消回弹。 */
    private val callback = object : OnBackPressedCallback(true) {
        override fun handleOnBackStarted(backEvent: BackEventCompat) {
            startGesture(backEvent)
        }

        override fun handleOnBackProgressed(backEvent: BackEventCompat) {
            followGesture(backEvent)
        }

        override fun handleOnBackCancelled() {
            cancelGesture()
        }

        override fun handleOnBackPressed() {
            commitClose()
        }
    }

    /** 注册到返回分发器（Activity 生命周期内有效）。 */
    fun install() {
        activity.onBackPressedDispatcher.addCallback(activity, callback)
    }

    /** 供返回按钮等 UI 触发同款"缩放后关闭"动画。 */
    fun closeWithAnimation() {
        commitClose()
    }

    // ---------------------------------------------------------------- 内部实现

    /** 手势开始：以手指落点为缩放锚点。 */
    private fun startGesture(backEvent: BackEventCompat) {
        page.animate().cancel()
        page.pivotX = backEvent.touchX.coerceIn(0f, page.width.toFloat())
        page.pivotY = backEvent.touchY.coerceIn(0f, page.height.toFloat())
        page.clipToOutline = true
        page.outlineProvider = cornerProvider
    }

    /** 手势推进：缩放/位移/圆角全部跟随进度。 */
    private fun followGesture(backEvent: BackEventCompat) {
        val progress = backEvent.progress
        val scale = BackScaleMaths.scaleFor(progress)
        page.scaleX = scale
        page.scaleY = scale
        page.translationX = BackScaleMaths.translationFor(
            progress,
            page.width.toFloat(),
            fromRightEdge = backEvent.swipeEdge == BackEventCompat.EDGE_RIGHT,
        )
        val radius = progress.coerceIn(0f, 1f) * RADIUS_MAX_DP * page.resources.displayMetrics.density
        cornerRadius = radius
        page.invalidateOutline()
    }

    /** 手势取消：弹簧回弹到原大。 */
    private fun cancelGesture() {
        SpringAnimation(page, SpringAnimation.SCALE_X).apply {
            spring = SpringForce(1f).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
            start()
        }
        SpringAnimation(page, SpringAnimation.SCALE_Y).apply {
            spring = SpringForce(1f).setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY)
            start()
        }
        page.animate().translationX(0f).setDuration(CANCEL_MS).start()
        resetCornersDelayed()
    }

    /** 松手提交（或按返回键）：缩到最小比例并淡出，然后关闭。 */
    private fun commitClose() {
        page.animate().cancel()
        page.animate()
            .scaleX(BackScaleMaths.MIN_SCALE * 0.96f)
            .scaleY(BackScaleMaths.MIN_SCALE * 0.96f)
            .translationX(0f)
            .alpha(0f)
            .setDuration(COMMIT_MS)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onClose()
                }
            })
            .start()
    }

    /** 回弹结束后把圆角裁剪还原，避免残留轮廓。 */
    private fun resetCornersDelayed() {
        page.postDelayed({
            if (page.scaleX >= 0.999f) {
                page.clipToOutline = false
                cornerRadius = 0f
                page.invalidateOutline()
                page.pivotX = page.width / 2f
                page.pivotY = page.height / 2f
            }
        }, CANCEL_MS + 40)
    }

    private companion object {
        /** 手势圆角上限（dp）。 */
        const val RADIUS_MAX_DP = 24f

        /** 取消回弹时长（ms）。 */
        const val CANCEL_MS = 220L

        /** 松手关闭动画时长（ms）。 */
        const val COMMIT_MS = 180L
    }
}
