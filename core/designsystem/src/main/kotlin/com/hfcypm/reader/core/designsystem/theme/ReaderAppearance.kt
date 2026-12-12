/**
 * ReaderAppearance.kt — 应用皮肤管理（core:designsystem）
 *
 * 职责：定义 [ReaderSkin] 节日/主题皮肤枚举，并把皮肤以
 * ThemeOverlay 的形式应用到 Context 主题。皮肤与系统浅/深色、
 * 阅读页背景相互独立；选择结果持久化在 SharedPreferences。
 */
package com.hfcypm.reader.core.designsystem.theme

import android.content.Context
import com.hfcypm.reader.core.designsystem.R

/** 皮肤与系统浅/深色外观、阅读页背景相互独立。 */
enum class ReaderSkin {
    CLASSIC,          // 经典
    SPRING_FESTIVAL,  // 春节
    CHRISTMAS,        // 圣诞
    HALLOWEEN,        // 万圣节
    MID_AUTUMN,       // 中秋
    QIXI,             // 七夕
    DUANWU,           // 端午
    GREEN,            // 森林绿
    OCEAN,            // 海洋
    AMBER,            // 琥珀
}

/** 皮肤存取与应用工具。 */
object ReaderAppearance {

    /** SharedPreferences 文件名。 */
    private const val PREFERENCES = "reader_appearance"

    /** 皮肤偏好键。 */
    private const val SKIN = "skin"

    /** 读取当前皮肤（非法值回退经典）。 */
    fun skin(context: Context): ReaderSkin {
        val value = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(SKIN, null)
        return ReaderSkin.entries.firstOrNull { it.name == value } ?: ReaderSkin.CLASSIC
    }

    /** 持久化当前皮肤选择。 */
    fun setSkin(context: Context, skin: ReaderSkin) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(SKIN, skin.name).apply()
    }

    /** 把持久化的皮肤应用到 Context 主题。 */
    fun applySkin(context: Context) = applySkin(context, skin(context))

    /** 把指定皮肤的 ThemeOverlay 应用到 Context 主题。 */
    fun applySkin(context: Context, skin: ReaderSkin) {
        val style = when (skin) {
            ReaderSkin.CLASSIC -> R.style.ThemeOverlay_Reader_Classic
            ReaderSkin.SPRING_FESTIVAL -> R.style.ThemeOverlay_Reader_Spring
            ReaderSkin.CHRISTMAS -> R.style.ThemeOverlay_Reader_Christmas
            ReaderSkin.HALLOWEEN -> R.style.ThemeOverlay_Reader_Halloween
            ReaderSkin.MID_AUTUMN -> R.style.ThemeOverlay_Reader_Midautumn
            ReaderSkin.QIXI -> R.style.ThemeOverlay_Reader_Qixi
            ReaderSkin.DUANWU -> R.style.ThemeOverlay_Reader_Duanwu
            ReaderSkin.GREEN -> R.style.ThemeOverlay_Reader_Forest
            ReaderSkin.OCEAN -> R.style.ThemeOverlay_Reader_Ocean
            ReaderSkin.AMBER -> R.style.ThemeOverlay_Reader_Amber
        }
        context.theme.applyStyle(style, true)
    }
}
