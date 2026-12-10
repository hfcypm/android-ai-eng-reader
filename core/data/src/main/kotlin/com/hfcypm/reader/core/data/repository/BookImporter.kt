package com.hfcypm.reader.core.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.hfcypm.reader.core.common.dispatcher.IoDispatcher
import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.dao.BookDao
import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookFormats
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.BookSource
import com.hfcypm.reader.core.reader.BookContentStore
import com.hfcypm.reader.core.reader.BookParseException
import com.hfcypm.reader.core.reader.LocalBookParser
import com.hfcypm.reader.core.reader.ReadabilityAnalyzer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.absoluteValue

/**
 * Shared import pipeline: copy → parse → grade readability → index chapters → persist.
 * Used by local SAF imports, catalog downloads and bundled presets.
 */
@Singleton
class BookImporter @Inject constructor(
    private val bookDao: BookDao,
    private val bookParser: LocalBookParser,
    private val contentStore: BookContentStore,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun importFromUri(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> = withContext(ioDispatcher) {
        val id = "local_${UUID.randomUUID()}"
        val directory = File(context.filesDir, "imports/$id")
        var copiedFile: File? = null
        try {
            val uri = Uri.parse(source)
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment.orEmpty()
            val extension = BookFormats.extensionOf(displayName).ifBlank {
                extensionFromMime(context.contentResolver.getType(uri))
            }
            if (extension !in BookFormats.supportedExtensions) {
                return@withContext AppResult.Failure(
                    AppError("UNSUPPORTED_FORMAT", "暂不支持这种文件，请选择 TXT、EPUB、PDF、MOBI、FB2、HTML、DOCX 等格式"),
                )
            }
            onProgress(BookImportProgress(3, "正在准备导入"))
            directory.mkdirs()
            val target = File(directory, "source.$extension").also { copiedFile = it }
            copyToPrivateStorage(uri, target) { percent ->
                onProgress(BookImportProgress(5 + percent * 35 / 100, "正在复制文件到书架 · $percent%"))
            }
            onProgress(BookImportProgress(42, "正在解析 ${BookFormats.displayName(extension)}"))
            val parserName = if (BookFormats.extensionOf(displayName).isBlank()) {
                "${displayName.ifBlank { "book" }}.$extension"
            } else {
                displayName
            }
            val parsed = bookParser.parse(target, parserName) { percent, message ->
                onProgress(BookImportProgress(42 + percent * 38 / 100, message))
            }
            onProgress(BookImportProgress(84, "正在计算阅读难度"))
            finishImport(id, parsed, target.absolutePath, BookSource.LOCAL, null, onProgress)
        } catch (cancelled: CancellationException) {
            copiedFile?.delete()
            directory.deleteRecursively()
            contentStore.delete(id)
            throw cancelled
        } catch (error: BookParseException) {
            copiedFile?.delete()
            directory.deleteRecursively()
            contentStore.delete(id)
            AppResult.Failure(AppError("PARSE_FAILED", error.message ?: "文件解析失败，请确认文件未损坏"))
        } catch (error: Exception) {
            copiedFile?.delete()
            directory.deleteRecursively()
            contentStore.delete(id)
            AppResult.Failure(AppError("IMPORT_FAILED", error.message?.takeIf { it.isNotBlank() } ?: "导入失败，请重新选择文件"))
        }
    }

    /** True when a book with this id is already on the shelf — used to make seeding idempotent. */
    suspend fun exists(bookId: String): Boolean = bookDao.getBook(bookId) != null

    suspend fun importFile(
        file: File,
        displayName: String,
        source: BookSource,
        author: String? = null,
        bookId: String? = null,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> = withContext(ioDispatcher) {
        try {
            onProgress(BookImportProgress(10, "正在解析 $displayName"))
            val parsed = bookParser.parse(file, displayName) { percent, message ->
                onProgress(BookImportProgress(10 + percent * 70 / 100, message))
            }
            val id = bookId?.takeIf { it.isNotBlank() }
                ?: "${source.name.lowercase()}_${UUID.randomUUID()}"
            finishImport(id, parsed, file.absolutePath, source, author, onProgress)
        } catch (error: BookParseException) {
            AppResult.Failure(AppError("PARSE_FAILED", error.message ?: "文件解析失败"))
        } catch (error: Exception) {
            AppResult.Failure(AppError("IMPORT_FAILED", error.message ?: "导入失败"))
        }
    }

    private suspend fun finishImport(
        id: String,
        parsed: com.hfcypm.reader.core.reader.ParsedBook,
        localPath: String,
        source: BookSource,
        authorOverride: String? = null,
        onProgress: (BookImportProgress) -> Unit,
    ): AppResult<Book> {
        val readability = ReadabilityAnalyzer.analyze(parsed.chapters.joinToString("\n") { it.content })
        onProgress(BookImportProgress(88, "正在建立本地阅读索引"))
        contentStore.save(id, parsed.chapters)
        val entity = BookEntity(
            id = id,
            title = parsed.title.trim().ifBlank { File(localPath).nameWithoutExtension },
            author = authorOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: parsed.author.trim().ifBlank { "佚名" },
            summary = parsed.summary.trim().ifBlank { summaryOf(parsed.chapters) },
            category = "",
            coverColor = coverColorFor(parsed.title),
            progress = 0,
            totalMinutes = parsed.totalMinutes,
            isFavorite = false,
            format = parsed.format,
            localPath = localPath,
            isInBookshelf = true,
            chapterCount = parsed.chapters.size,
            wordCount = parsed.wordCount,
            importedAt = System.currentTimeMillis(),
            lastReadChapter = 0,
            shelfOrder = bookDao.count(),
            source = source.name,
            difficultyScore = readability.score,
            difficultyLevel = readability.level.name,
        )
        bookDao.upsert(entity)
        onProgress(BookImportProgress(100, "导入成功"))
        return AppResult.Success(entity.toDomain())
    }

    private fun summaryOf(chapters: List<BookChapter>): String {
        val first = chapters.firstOrNull()?.content.orEmpty()
        val compact = first.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        return if (compact.length <= 120) compact else compact.take(120).trimEnd() + "…"
    }

    private fun coverColorFor(title: String): Long {
        val palette = listOf(0xFF3F5968, 0xFF7A5C48, 0xFF4C6B57, 0xFF6B4C6B, 0xFF2F5D7C, 0xFF8A6D3B)
        return palette[(title.hashCode().absoluteValue) % palette.size]
    }

    private fun queryDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        }.getOrNull()
    }

    private fun querySize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getLong(index) else -1L
                } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun copyToPrivateStorage(uri: Uri, target: File, onProgress: (Int) -> Unit) {
        val total = querySize(uri)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw BookParseException("无法读取所选文件")
        input.use { source ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var copied = 0L
                var lastPercent = -1
                while (true) {
                    val read = source.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    copied += read
                    if (total > 0) {
                        val percent = (copied * 100 / total).toInt().coerceIn(0, 100)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                }
                if (total <= 0) onProgress(100)
            }
        }
    }

    private fun extensionFromMime(mime: String?): String = when (mime) {
        "text/plain" -> "txt"
        "text/markdown", "text/x-markdown" -> "md"
        "text/html", "application/xhtml+xml" -> "html"
        "application/epub+zip" -> "epub"
        "application/pdf" -> "pdf"
        "application/x-mobipocket-ebook" -> "mobi"
        "application/rtf" -> "rtf"
        else -> ""
    }
}
