package com.hfcypm.reader.core.model

import kotlinx.serialization.Serializable

/** Where a shelf book came from. */
enum class BookSource { PRESET, LOCAL, GUTENDEX }

/** Reading difficulty derived from Flesch Reading Ease at import time. */
enum class DifficultyLevel {
    ELEMENTARY,
    INTERMEDIATE,
    UPPER_INTERMEDIATE,
    ADVANCED,
}

/** A local bookshelf entry. Infrastructure modules own persistence and mapping. */
data class Book(
    val id: String,
    val title: String,
    val author: String,
    val summary: String,
    val category: String = "",
    val coverColor: Long = 0xFF3F5968,
    val progress: Int = 0,
    val totalMinutes: Int = 0,
    val isFavorite: Boolean = false,
    val format: String = DEFAULT_FORMAT,
    val localPath: String = "",
    val isInBookshelf: Boolean = true,
    val chapterCount: Int = 0,
    val wordCount: Int = 0,
    val importedAt: Long = 0L,
    val lastReadChapter: Int = 0,
    val shelfOrder: Int = 0,
    val source: BookSource = BookSource.LOCAL,
    val difficultyScore: Double = 0.0,
    val difficultyLevel: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
) {
    val isFinished: Boolean get() = progress >= 100
    val isLocal: Boolean get() = localPath.isNotBlank()

    companion object {
        const val DEFAULT_FORMAT = "TXT"
    }
}

/** A normalized chapter that the native reader can render without format-specific code. */
@Serializable
data class BookChapter(
    val index: Int,
    val title: String,
    val content: String,
)

/** User-visible progress emitted while a document is copied, parsed and indexed. */
data class BookImportProgress(
    val percent: Int,
    val message: String,
)

/** A public-domain book exposed by the Gutendex catalog. */
data class CatalogBook(
    val catalogId: String,
    val title: String,
    val author: String,
    val summary: String,
    val downloadUrl: String,
    val format: String,
    val downloadCount: Int = 0,
)

/** Formats that have a native import path. Other files are rejected with a clear message. */
object BookFormats {
    val supportedExtensions = setOf(
        "txt", "text", "log", "md", "markdown",
        "epub", "pdf", "mobi", "prc", "azw", "azw3",
        "fb2", "html", "htm", "xhtml", "docx", "odt", "rtf",
    )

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

    fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()

    fun isSupported(fileName: String): Boolean = extensionOf(fileName) in supportedExtensions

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
