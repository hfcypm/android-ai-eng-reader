/**
 * ParsedBook.kt — 解析结果模型（core:reader）
 *
 * 职责：[LocalBookParser] 各格式解析器的统一输出——书名、作者、
 * 简介、格式与标准化章节列表；并派生全书字数与预估阅读时长。
 * [BookParseException] 为解析失败的统一异常。
 */
package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.model.BookChapter

/**
 * 解析完成的书籍：元信息 + 标准化章节。
 * 预估时长按 350 词/分钟的平均阅读速度折算。
 */
data class ParsedBook(
    val title: String,
    val author: String,
    val summary: String,
    val format: String,
    val chapters: List<BookChapter>,
    /** 影印页（扫描版）等无正文内容时按页折算的字数；0 表示自动统计正文。 */
    val wordCountOverride: Int = 0,
) {
    /** 全书字数（非空白字符计；影印页书按页折算）。 */
    val wordCount: Int = if (wordCountOverride > 0) {
        wordCountOverride
    } else {
        chapters.sumOf { BookTextUtils.wordCount(it.content) }
    }

    /** 预估总阅读时长（分钟，至少 1）。 */
    val totalMinutes: Int = (wordCount / 350).coerceAtLeast(1)
}

/**
 * 影印页标记：扫描版 PDF 无文本层时，章节正文写入 "[[pdf-page:N]]"
 * （N 为 1 起的页码），阅读页据此渲染原始 PDF 画面而不是文本。
 */
object PdfPageMarkers {
    private const val PREFIX = "[[pdf-page:"
    private const val SUFFIX = "]]"

    /** 生成第 [page] 页（1 起）的章节正文标记。 */
    fun markerOf(page: Int): String = PREFIX + page + SUFFIX

    /** 若 [content] 是影印页标记则返回页码（1 起），否则 null。 */
    fun pageOf(content: String): Int? {
        val text = content.trim()
        if (!text.startsWith(PREFIX) || !text.endsWith(SUFFIX)) return null
        return text.removePrefix(PREFIX).removeSuffix(SUFFIX).toIntOrNull()?.takeIf { it > 0 }
    }
}

/** 解析失败异常（文件损坏、格式不支持等）。 */
class BookParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
