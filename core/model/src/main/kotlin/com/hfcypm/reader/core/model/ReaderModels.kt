/**
 * ReaderModels.kt — 主导航与外观模型（core:model）
 *
 * 职责：定义底部导航的 4 个根页面 Tab 配置与浅色/深色主题模式。
 * Tab 的 [route] 同时用作 Fragment 的 tag，使 show/hide 切换时
 * 各页面保留视图状态与 ViewModel。
 */
package com.hfcypm.reader.core.model

/**
 * 配置驱动的根导航 Tab。稳定的 [route] 同时作为 Fragment tag，
 * 外壳用 show/hide 事务切换页面，每个 Tab 的视图状态得以保留。
 */
enum class MainTab(
    val index: Int,     // 底部导航位置
    val pageKey: String, // 页面标识键
    val route: String,   // Fragment tag / 路由名
) {
    HOME(0, "home", "home"),          // 发现页
    BOOKSHELF(1, "bookshelf", "bookshelf"), // 书架
    WORDS(2, "words", "words"),       // 生词本
    MINE(3, "mine", "mine"),          // 我的/设置
    ;

    companion object {
        /** Tab 全量配置（顺序即展示顺序）。 */
        val TABS_CONFIG: List<MainTab> = entries
    }
}

/** 浅色/深色外观模式，与皮肤、阅读页背景相互独立。 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }
