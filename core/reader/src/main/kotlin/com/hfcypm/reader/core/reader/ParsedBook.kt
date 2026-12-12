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
) {
    /** 全书字数（非空白字符计）。 */
    val wordCount: Int = chapters.sumOf { BookTextUtils.wordCount(it.content) }

    /** 预估总阅读时长（分钟，至少 1）。 */
    val totalMinutes: Int = (wordCount / 350).coerceAtLeast(1)
}

/** 解析失败异常（文件损坏、格式不支持等）。 */
class BookParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
