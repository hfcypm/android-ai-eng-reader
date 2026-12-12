/**
 * BookImporter.kt — 书籍导入流水线（core:data）
 *
 * 职责：统一的导入管线：复制到私有存储 → 解析为标准化章节 →
 * 计算 Flesch 阅读难度 → 建立正文索引 → 写入数据库。
 * 本地 SAF 导入、目录下载、内置预置书三条入口共用本管线；
 * 任一阶段失败/取消都会清理半成品文件与索引。
 */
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
 * 共享导入管线：复制 → 解析 → 难度分级 → 建立章节索引 → 持久化。
 * 本地 SAF 导入、目录下载与内置预置书均复用此管线。
 */
@Singleton
class BookImporter @Inject constructor(
    private val bookDao: BookDao,
    private val bookParser: LocalBookParser,
    private val contentStore: BookContentStore,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    /**
     * 从 Uri（SAF 选择器返回的 content:// 等）导入文档。
     * 失败/取消时清理已复制文件与半成品索引。
     */
    suspend fun importFromUri(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> = withContext(ioDispatcher) {
        val id = "local_${UUID.randomUUID()}"
        val directory = File(context.filesDir, "imports/$id")
        var copiedFile: File? = null
        try {
            val uri = Uri.parse(source)
            // 解析显示名与扩展名；扩展名缺失时按 MIME 猜测
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment.orEmpty()
            // 大小上限：超过 100MB 的文件直接拒绝，给出"暂不支持"导入提示
            if (querySize(uri) > MAX_IMPORT_BYTES) {
                return@withContext AppResult.Failure(AppError("FILE_TOO_LARGE", OVERSIZE_MESSAGE))
            }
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
            // 阶段一：复制到应用私有存储（进度 5%-40%）
            val target = File(directory, "source.$extension").also { copiedFile = it }
            copyToPrivateStorage(uri, target) { percent ->
                onProgress(BookImportProgress(5 + percent * 35 / 100, "正在复制文件到书架 · $percent%"))
            }
            // 阶段二：解析为标准化章节（进度 42%-80%）
            onProgress(BookImportProgress(42, "正在解析 ${BookFormats.displayName(extension)}"))
            val parserName = if (BookFormats.extensionOf(displayName).isBlank()) {
                "${displayName.ifBlank { "book" }}.$extension"
            } else {
                displayName
            }
            val parsed = bookParser.parse(target, parserName) { percent, message ->
                onProgress(BookImportProgress(42 + percent * 38 / 100, message))
            }
            // 阶段三：难度分级 + 入库（进度 84%-100%）
            onProgress(BookImportProgress(84, "正在计算阅读难度"))
            finishImport(id, parsed, target.absolutePath, BookSource.LOCAL, null, onProgress)
        } catch (cancelled: CancellationException) {
            // 取消也视为失败：清理半成品，避免残留垃圾文件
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

    /** 该 id 的书是否已入库——预置书种子据此实现幂等。 */
    suspend fun exists(bookId: String): Boolean = bookDao.getBook(bookId) != null

    /**
     * 从本地文件导入（预置书/目录下载入口）。
     *
     * @param source 书籍来源（PRESET/GUTENDEX/LOCAL）
     * @param author 作者覆盖（元数据缺失时使用）
     * @param bookId 指定稳定 id（预置书用 preset_<文件名>；null 时自动生成 UUID）
     */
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

    /**
     * 导入收尾：难度分级 → 建立正文索引 → 组装实体并 upsert 入库。
     * 稳定 id 保证重复导入同一本书是幂等覆盖而非重复建行。
     */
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
            shelfOrder = bookDao.count(), // 新书排在书架末尾
            source = source.name,
            difficultyScore = readability.score,
            difficultyLevel = readability.level.name,
        )
        bookDao.upsert(entity)
        onProgress(BookImportProgress(100, "导入成功"))
        return AppResult.Success(entity.toDomain())
    }

    /** 无摘要时取首章正文前 120 字作为简介。 */
    private fun summaryOf(chapters: List<BookChapter>): String {
        val first = chapters.firstOrNull()?.content.orEmpty()
        val compact = first.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        return if (compact.length <= 120) compact else compact.take(120).trimEnd() + "…"
    }

    /** 按书名哈希从调色板取稳定的封面色块。 */
    private fun coverColorFor(title: String): Long {
        val palette = listOf(0xFF3F5968, 0xFF7A5C48, 0xFF4C6B57, 0xFF6B4C6B, 0xFF2F5D7C, 0xFF8A6D3B)
        return palette[(title.hashCode().absoluteValue) % palette.size]
    }

    /** 查询 Uri 的显示文件名（file:// 直接取路径末段）。 */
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

    /** 查询 Uri 的文件大小（未知返回 -1；file:// 直接读文件长度）。 */
    private fun querySize(uri: Uri): Long {
        if (uri.scheme == "file") return uri.path?.let { File(it).length() } ?: -1L
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getLong(index) else -1L
                } ?: -1L
        }.getOrDefault(-1L)
    }

    /** 把 Uri 内容复制到私有存储，按字节数回调百分比进度。 */
    private fun copyToPrivateStorage(uri: Uri, target: File, onProgress: (Int) -> Unit) {
        val total = querySize(uri)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw BookParseException("无法读取所选文件")
        input.use { source ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024) // 64KB 复制缓冲区
                var copied = 0L
                var lastPercent = -1
                while (true) {
                    val read = source.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    copied += read
                    // 未知大小的来源按字节硬限，防止超大文件撑爆私有存储
                    if (copied > MAX_IMPORT_BYTES) throw BookParseException(OVERSIZE_MESSAGE)
                    if (total > 0) {
                        val percent = (copied * 100 / total).toInt().coerceIn(0, 100)
                        // 仅在百分比变化时回调，避免刷屏
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                }
                if (total <= 0) onProgress(100) // 大小未知时最后直接报满
            }
        }
    }

    /** MIME 类型 → 扩展名猜测（识别不了返回空串）。 */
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

    companion object {
        /** 导入文件大小上限：100MB（含 uri 预检与复制硬限两道关卡）。 */
        const val MAX_IMPORT_BYTES = 100L * 1024 * 1024

        /** 超出大小上限时的导入提示文案（与"暂不支持这种文件"同风格）。 */
        const val OVERSIZE_MESSAGE = "暂不支持超过 100MB 的文件，请选择 100MB 以内的文件"
    }
}
