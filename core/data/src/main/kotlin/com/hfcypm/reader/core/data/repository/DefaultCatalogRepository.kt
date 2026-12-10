/**
 * DefaultCatalogRepository.kt — 公版书目录仓储实现（core:data）
 *
 * 职责：实现 [CatalogRepository] 契约——Gutendex 目录搜索与下载。
 * 下载完成后复用 [BookImporter] 管线导入书架（EPUB 优先，TXT 兜底）。
 */
package com.hfcypm.reader.core.data.repository

import android.content.Context
import com.hfcypm.reader.core.common.dispatcher.IoDispatcher
import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.CatalogRepository
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.BookSource
import com.hfcypm.reader.core.model.CatalogBook
import com.hfcypm.reader.core.network.gutendex.GutendexClient
import com.hfcypm.reader.core.network.gutendex.GutendexBookDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/** 公版书目录仓储默认实现（数据源 Gutendex）。 */
class DefaultCatalogRepository @Inject constructor(
    private val gutendexClient: GutendexClient,
    private val bookImporter: BookImporter,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CatalogRepository {

    /** 按关键字搜索 Gutendex 目录，DTO 映射为领域模型。 */
    override suspend fun search(query: String): AppResult<List<CatalogBook>> = withContext(ioDispatcher) {
        when (val response = gutendexClient.search(query)) {
            is AppResult.Failure -> response
            is AppResult.Success -> AppResult.Success(response.data.results.map { it.toCatalogBook() })
        }
    }

    /**
     * 下载目录书籍并导入书架：
     * 下载全文（进度 5%-55%）→ 落盘 → 复用导入管线（55%-100%）。
     */
    override suspend fun download(
        book: CatalogBook,
        onProgress: (BookImportProgress) -> Unit,
    ): AppResult<Book> = withContext(ioDispatcher) {
        onProgress(BookImportProgress(5, "正在下载《${book.title}》"))
        val bytes = when (val result = gutendexClient.download(book.downloadUrl)) {
            is AppResult.Failure -> return@withContext result
            is AppResult.Success -> result.data
        }
        if (bytes.isEmpty()) {
            return@withContext AppResult.Failure(AppError("DOWNLOAD_EMPTY", "下载内容为空，请稍后重试"))
        }
        onProgress(BookImportProgress(55, "已下载 ${(bytes.size / 1024).coerceAtLeast(1)} KB，正在导入"))
        val extension = if (book.format.equals("EPUB", ignoreCase = true)) "epub" else "txt"
        val directory = File(context.filesDir, "imports/catalog_${book.catalogId}").apply { mkdirs() }
        val target = File(directory, "source.$extension")
        runCatching { target.writeBytes(bytes) }
            .onFailure {
                return@withContext AppResult.Failure(AppError("WRITE_FAILED", "无法保存下载文件"))
            }
        bookImporter.importFile(target, "${book.title}.$extension", BookSource.GUTENDEX, author = book.author) { progress ->
            onProgress(BookImportProgress(55 + progress.percent * 45 / 100, progress.message))
        }
    }

    /** Gutendex DTO → 目录领域模型（EPUB 下载链接优先，TXT 兜底）。 */
    private fun GutendexBookDto.toCatalogBook(): CatalogBook {
        val epub = formats.entries.firstOrNull { it.key.startsWith("application/epub+zip") }?.value
        val text = formats.entries.firstOrNull { it.key.startsWith("text/plain") }?.value
        val url = epub ?: text ?: formats.values.firstOrNull().orEmpty()
        val format = if (epub != null) "EPUB" else "TXT"
        return CatalogBook(
            catalogId = id.toString(),
            title = title,
            author = authors.firstOrNull()?.name ?: "Unknown",
            summary = subjects.take(3).joinToString(" · "),
            downloadUrl = url,
            format = format,
            downloadCount = downloadCount,
        )
    }
}
