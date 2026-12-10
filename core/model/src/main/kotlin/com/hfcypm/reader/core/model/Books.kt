/**
 * Books.kt — 书籍领域模型（core:model）
 *
 * 职责：定义书架书籍、章节、导入进度、目录书籍等核心业务模型，
 * 以及导入支持的文件格式集合。纯数据定义，不含任何持久化/网络逻辑，
 * 基础设施模块（core:data / core:database）负责持久化与映射。
 */
package com.hfcypm.reader.core.model

import kotlinx.serialization.Serializable

/** 书架书籍的来源：预置 / 本地导入 / Gutendex 目录下载。 */
enum class BookSource { PRESET, LOCAL, GUTENDEX }

/** 导入时由 Flesch 可读性公式计算出的阅读难度分级。 */
enum class DifficultyLevel {
    ELEMENTARY,          // 入门（Flesch > 80）
    INTERMEDIATE,        // 中级（Flesch > 60）
    UPPER_INTERMEDIATE,  // 中高级（Flesch > 50）
    ADVANCED,            // 高级（其余）
}

/** 书架条目：一本书在本地书架上的完整业务状态。 */
data class Book(
    val id: String,
    val title: String,
    val author: String,
    val summary: String,
    val category: String = "",
    val coverColor: Long = 0xFF3F5968,  // 封面色块（无封面时的占位色）
    val progress: Int = 0,              // 阅读进度百分比 0-100
    val totalMinutes: Int = 0,          // 预估总阅读时长（分钟）
    val isFavorite: Boolean = false,
    val format: String = DEFAULT_FORMAT,
    val localPath: String = "",         // 正文 JSON 的本地文件路径
    val isInBookshelf: Boolean = true,  // 是否在书架上（软删除标记）
    val chapterCount: Int = 0,
    val wordCount: Int = 0,
    val importedAt: Long = 0L,          // 导入时间戳，用于排序
    val lastReadChapter: Int = 0,       // 上次阅读的章节索引
    val shelfOrder: Int = 0,            // 书架手动排序权重
    val source: BookSource = BookSource.LOCAL,
    val difficultyScore: Double = 0.0,  // Flesch 原始分值
    val difficultyLevel: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
) {
    /** 是否已读完（进度达到 100%）。 */
    val isFinished: Boolean get() = progress >= 100

    /** 是否已有本地正文（可离线阅读）。 */
    val isLocal: Boolean get() = localPath.isNotBlank()

    companion object {
        /** 默认文件格式。 */
        const val DEFAULT_FORMAT = "TXT"
    }
}

/** 标准化章节：阅读器直接渲染的统一结构，与原始文件格式无关。 */
@Serializable
data class BookChapter(
    val index: Int,
    val title: String,
    val content: String,
)

/** 导入过程的用户可见进度（复制/解析/入库各阶段）。 */
data class BookImportProgress(
    val percent: Int,
    val message: String,
)

/** Gutendex 公共版权目录中的书籍条目。 */
data class CatalogBook(
    val catalogId: String,
    val title: String,
    val author: String,
    val summary: String,
    val downloadUrl: String,
    val format: String,
    val downloadCount: Int = 0,  // 下载热度，用于排序
)

/** 支持原生导入的文件格式集合；其余文件会以明确提示被拒绝。 */
object BookFormats {

    /** 支持导入的文件扩展名（小写）。 */
    val supportedExtensions = setOf(
        "txt", "text", "log", "md", "markdown",
        "epub", "pdf", "mobi", "prc", "azw", "azw3",
        "fb2", "html", "htm", "xhtml", "docx", "odt", "rtf",
    )

    /** 系统文件选择器使用的 MIME 类型列表（含通配兜底）。 */
    val pickerMimeTypes = arrayOf(
        "text/plain",
        "text/markdown",
        "text/x-markdown",
        "text/html",
        "application/epub+zip",
        "application/zip",
        "application/x-zip-compressed",
        "application/pdf",
        "application/x-mobipocket-ebook",
        "application/vnd.amazon.ebook",
        "application/x-fictionbook+xml",
        "application/rtf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.oasis.opendocument.text",
        "application/octet-stream",
        "*/*",
    )

    /** 取文件名的小写扩展名（无扩展名时返回空串）。 */
    fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()

    /** 判断文件名是否为受支持的导入格式。 */
    fun isSupported(fileName: String): Boolean = extensionOf(fileName) in supportedExtensions

    /** 扩展名转用户可读的格式展示名。 */
    fun displayName(extension: String): String = when (extension.lowercase()) {
        "txt", "text", "log" -> "TXT"
        "md", "markdown" -> "Markdown"
        "epub" -> "EPUB"
        "pdf" -> "PDF"
        "mobi", "prc" -> "MOBI"
        "azw", "azw3" -> "AZW3"
        "fb2" -> "FB2"
        "html", "htm", "xhtml" -> "HTML"
        "docx" -> "DOCX"
        "odt" -> "ODT"
        "rtf" -> "RTF"
        else -> extension.uppercase(java.util.Locale.US).ifBlank { "未知格式" }
    }
}
