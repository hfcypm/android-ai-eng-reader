/**
 * BookTextUtils.kt — 纯文本书籍处理工具（core:reader）
 *
 * 职责：TXT 等纯文本的解码（BOM/UTF-16/GB18030 自动识别）、
 * 中英文章节标题正则（第X章、序章/楔子/尾声、自序/小引/后记、
 * 《篇名》独立行、一、篇名式编号标题、Chapter N）切章（无标题时按 8000 字分块）、
 * 简介截取与字数统计。内部工具对象，仅 core:reader 内可见。
 */
package com.hfcypm.reader.core.reader

import com.hfcypm.reader.core.model.BookChapter
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** 纯文本书籍处理内部工具：解码、切章、摘要、字数。 */
internal object BookTextUtils {
    /** 章节标题行正则：支持"第X章节卷回部篇集"、序章/楔子/尾声、Chapter N 等形式。 */
    private val chapterHeading = Regex(
        pattern = """^[\t \u3000]*(第[零一二三四五六七八九十百千万两0-9]{1,12}[章节卷回部篇集](?:[\t :：、._—-]+[^\n]{0,38})?|序章[^\n]{0,24}|楔子[^\n]{0,24}|尾声[^\n]{0,24}|(?:自序|小引|后记|前言|序言|附录)(?:[\t :：、._—-]+[^\n]{0,24})?|《[^\n《》]{1,24}》|[一二三四五六七八九十百千0-9]{1,4}[、．.](?![^\n]*[。！？…])[^\n]{1,30}|Chapter[\t ]+[0-9IVXLCDM]+[^\n]{0,38}|CHAPTER[\t ]+[0-9IVXLCDM]+[^\n]{0,38})[\t ]*$""",
        options = setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE),
    )

    /**
     * 字节流 → 字符串解码：
     * 1. 识别 BOM（UTF-8/UTF-16LE/UTF-16BE）；
     * 2. 严格 UTF-8 解码失败时回退 GB18030（兼容常见中文旧编码）；
     * 3. 统一换行为 \n 并去掉残留 BOM。
     */
    fun decode(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val strictUtf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        }.getOrNull()
        return (strictUtf8 ?: String(bytes, charset("GB18030")))
            .trimStart('\uFEFF')
            .replace("\r\n", "\n")
            .replace('\r', '\n')
    }

    /**
     * 按章节标题切章；无任何标题命中时按固定长度分块 [chunk]。
     * 标题前的长段文字单独成"序"章。
     */
    fun chapterize(raw: String, fallbackTitle: String): List<BookChapter> {
        val text = raw.replace("\u0000", "").trim()
        if (text.isBlank()) return emptyList()
        val headings = chapterHeading.findAll(text).toList()
        if (headings.isEmpty()) return chunk(text)

        val chapters = mutableListOf<BookChapter>()
        val preface = text.substring(0, headings.first().range.first).trim()
        if (preface.length >= 80) {
            chapters += BookChapter(0, "序", preface)
        }
        headings.forEachIndexed { index, match ->
            val bodyStart = match.range.last + 1
            val bodyEnd = headings.getOrNull(index + 1)?.range?.first ?: text.length
            val body = text.substring(bodyStart, bodyEnd).trim()
            // 只要有标题行就足以成章；诗歌等极短章节不能因为
            // 正文不足固定长度而消失。
            if (body.isNotEmpty()) {
                chapters += BookChapter(
                    index = chapters.size,
                    title = match.value.trim().take(60),
                    content = body,
                )
            }
        }
        return if (chapters.isEmpty()) chunk(text) else chapters
    }

    /** 提取简介：正文各行压缩为空格分隔后截取 [limit] 字（超出加省略号）。 */
    fun summaryOf(text: String, limit: Int = 120): String {
        val compact = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return if (compact.length <= limit) compact else compact.take(limit).trimEnd() + "…"
    }

    /** 字数统计（按非空白字符计）。 */
    fun wordCount(text: String): Int = text.count { !it.isWhitespace() }

    /** 无章节标题时的兜底切块：每块约 8000 字，尽量在段落换行处断开。 */
    private fun chunk(text: String): List<BookChapter> {
        val chunkSize = 8_000 // 每块目标字数
        if (text.length <= chunkSize) return listOf(BookChapter(0, "正文", text))
        val result = mutableListOf<BookChapter>()
        var start = 0
        while (start < text.length) {
            var end = minOf(start + chunkSize, text.length)
            if (end < text.length) {
                // 块尾尽量退回到最近的段落换行处（太靠前则不退）
                val paragraphBreak = text.lastIndexOf('\n', end)
                if (paragraphBreak > start + chunkSize / 2) end = paragraphBreak
            }
            val content = text.substring(start, end).trim()
            if (content.isNotEmpty()) {
                result += BookChapter(result.size, "第 ${result.size + 1} 节", content)
            }
            start = if (end <= start) minOf(start + chunkSize, text.length) else end
        }
        return result.ifEmpty { listOf(BookChapter(0, "正文", text)) }
    }
}
