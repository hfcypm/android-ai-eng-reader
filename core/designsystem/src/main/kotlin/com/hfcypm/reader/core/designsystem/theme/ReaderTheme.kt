/**
 * ReaderTheme.kt — 主题取值桥接（core:designsystem）
 *
 * 职责：给自定义 View 提供轻量的主题工具——深色模式判定与
 * 主题属性颜色解析，避免自定义 View 依赖 app 模块资源。
 */
package com.hfcypm.reader.core.designsystem.theme

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt

/** 自定义 View 使用的小型主题桥接（不依赖 app 资源）。 */
object ReaderTheme {

    /** 当前是否深色模式。 */
    fun isDarkTheme(context: Context): Boolean {
        val nightFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightFlags == Configuration.UI_MODE_NIGHT_YES
    }

    /** 解析主题属性为颜色值（属性缺失返回 0）。 */
    @ColorInt
    fun resolveAttrColor(context: Context, @AttrRes attrRes: Int): Int {
        val typedValue = TypedValue()
        if (!context.theme.resolveAttribute(attrRes, typedValue, true)) return 0
        return if (typedValue.resourceId != 0) {
            context.getColor(typedValue.resourceId)
        } else {
            typedValue.data
        }
    }
}
