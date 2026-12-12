/**
 * SkinChangeHost.kt — 皮肤切换宿主契约（core:ui）
 *
 * 职责：让宿主 Activity 不替换窗口即可切换应用皮肤
 * （节日皮肤等，保留 Fragment 实例与业务状态）。
 */
package com.hfcypm.reader.core.ui.navigation

import com.hfcypm.reader.core.designsystem.theme.ReaderSkin

/** 允许宿主在不重建 Activity 窗口的前提下切换应用皮肤。 */
interface SkinChangeHost {

    /** 切换到指定皮肤。 */
    fun changeSkin(skin: ReaderSkin)
}
