/**
 * ArticleSanitizer.kt — HTML 正文提取（core:reader）
 *
 * 职责：用 Jsoup 从 HTML 中抽取纯文本，供原生阅读页渲染。
 * 过短的"伪文章"（广告页等）会被拒绝，超长内容截断到安全上限。
 */
package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import org.jsoup.Jsoup

/** 面向原生阅读页的纯文本提取边界。 */
class ArticleSanitizer {

    /**
     * 提取 HTML 正文纯文本。
     * 内容短于 [MIN_ARTICLE_LENGTH] 视为无效文章返回失败；
     * 超长内容截断到 [MAX_ARTICLE_LENGTH]。
     */
    fun extract(html: String): AppResult<String> {
        val text = Jsoup.parse(html).text()
        if (text.length < MIN_ARTICLE_LENGTH) {
            return AppResult.Failure(AppError("ARTICLE_TOO_SHORT", "Article content is too short"))
        }
        return AppResult.Success(text.take(MAX_ARTICLE_LENGTH))
    }

    companion object {
        /** 有效文章的最小长度（过短视为广告/空页）。 */
        const val MIN_ARTICLE_LENGTH = 20

        /** 提取文本的最大长度上限（防内存膨胀）。 */
        const val MAX_ARTICLE_LENGTH = 100_000
    }
}
