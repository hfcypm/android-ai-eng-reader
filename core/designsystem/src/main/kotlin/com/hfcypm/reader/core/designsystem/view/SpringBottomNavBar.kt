/**
 * SpringBottomNavBar.kt — 底部导航栏（core:designsystem）
 *
 * 职责：4 个根页面 Tab（发现/书架/生词/我的）的液态玻璃底部导航，
 * 继承 [LiquidGlassTabBar]：弹簧水滴指示器、实时背景折射、
 * 触摸拖拽跟滑。业务侧通过 [setOnTabSelectedListener] 监听切换。
 */
package com.hfcypm.reader.core.designsystem.view

import android.content.Context
import android.util.AttributeSet
import com.hfcypm.reader.core.designsystem.R
import com.hfcypm.reader.core.model.MainTab

/**
 * 参考应用液态玻璃 TabBar 改造的根导航栏：
 * 弹簧水滴、实时背景折射、触摸拖拽跟滑。
 */
class SpringBottomNavBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LiquidGlassTabBar<MainTab>(context, attrs, defStyleAttr) {

    /** Tab 选中回调。 */
    private var onTabSelectedListener: ((MainTab) -> Unit)? = null

    init {
        // 4 个根页面 Tab 配置（顺序即展示顺序）
        setItems(
            newItems = listOf(
                Item(MainTab.HOME, R.drawable.ic_nav_home, labelRes = R.string.tab_home),
                Item(MainTab.BOOKSHELF, R.drawable.ic_bookshelf, labelRes = R.string.tab_bookshelf),
                Item(MainTab.WORDS, R.drawable.ic_book_open, labelRes = R.string.tab_words),
                Item(MainTab.MINE, R.drawable.ic_nav_mine, labelRes = R.string.tab_mine),
            ),
            selectedKey = MainTab.HOME,
        )
        setOnItemSelectedListener { item ->
            onTabSelectedListener?.invoke(item.key)
        }
    }

    /** 注册 Tab 选中监听。 */
    fun setOnTabSelectedListener(listener: (MainTab) -> Unit) {
        onTabSelectedListener = listener
    }

    /** 编程方式选中 Tab（可关闭动画、可不派发监听）。 */
    fun selectTab(tab: MainTab, animate: Boolean = true, dispatch: Boolean = false) {
        selectKey(tab, animate = animate, dispatch = dispatch)
    }
}
