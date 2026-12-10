/**
 * LanguageChangeHost.kt — 语言切换宿主契约（core:ui）
 *
 * 职责：让宿主 Activity 不销毁窗口即可刷新本地化 UI
 * （重建视图树与文案，保留 Fragment 实例与业务状态）。
 */
package com.hfcypm.reader.core.ui.navigation

/** 允许宿主在不重建 Activity 窗口的前提下刷新本地化 UI。 */
interface LanguageChangeHost {

    /** 切换界面语言（BCP-47 标签，如 zh-CN / en）。 */
    fun changeLanguage(languageTag: String)
}
