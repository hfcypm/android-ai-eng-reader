/**
 * DisplayFormatters.kt — 展示格式化工具（feature:reader）
 *
 * 职责：字数（中文"万"单位 / 英文千分位）与分类标签的本地化
 * 展示格式化，供阅读器与书架卡片复用。
 */
package com.hfcypm.reader.feature.reader

import java.util.Locale
import android.content.Context
import com.hfcypm.reader.core.designsystem.R as DesignR

/**
 * 字数展示：中文环境 1 万以上转"X.X 万"，其余用千分位；0 显示占位符。
 */
internal fun formatWordCount(count: Int, context: Context): String = when {
    count >= 10_000 && context.resources.configuration.locales[0].language != "en" ->
        context.getString(DesignR.string.unit_ten_thousand, count / 10_000f)
    count > 0 -> String.format(Locale.getDefault(), "%,d", count)
    else -> "—"
}

/** 纯数字千分位格式化；0 显示占位符 —。 */
internal fun formatPlainCount(count: Int): String =
    if (count > 0) String.format(Locale.getDefault(), "%,d", count) else "—"

/** 分类中文名 → 本地化文案（未知分类原样返回）。 */
internal fun categoryLabel(context: Context, category: String): String {
    val id = when (category) {
        "全部" -> DesignR.string.category_all
        "小说" -> DesignR.string.category_fiction
        "散文" -> DesignR.string.category_essays
        "社科" -> DesignR.string.category_social_science
        "科幻" -> DesignR.string.category_scifi
        "本地导入" -> DesignR.string.category_local
        else -> return category
    }
    return context.getString(id)
}
