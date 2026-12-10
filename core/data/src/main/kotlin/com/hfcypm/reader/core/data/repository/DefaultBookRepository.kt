package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.common.dispatcher.IoDispatcher
import com.hfcypm.reader.core.common.result.AppError
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.data.seed.SeedPresets
import com.hfcypm.reader.core.database.dao.BookDao
import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.domain.repository.BookRepository
import com.hfcypm.reader.core.domain.repository.PresetSeedResult
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.reader.BookContentStore
import com.hfcypm.reader.core.reader.LocalBookParser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

class DefaultBookRepository @Inject constructor(
    private val bookDao: BookDao,
    private val bookImporter: BookImporter,
    private val seedPresets: SeedPresets,
    private val bookParser: LocalBookParser,
    private val contentStore: BookContentStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BookRepository {
    override fun observeBooks(): Flow<List<Book>> =
        bookDao.observeShelfBooks().map { entities -> entities.map(BookEntity::toDomain) }

    override fun observeBook(bookId: String): Flow<Book?> =
        bookDao.observeBook(bookId).map { it?.toDomain() }

    override suspend fun importBook(
        source: String,
        onProgress: (BookImportProgress) -> Unit,
    ): AppResult<Book> = bookImporter.importFromUri(source, onProgress)

    override suspend fun removeBook(bookId: String) {
        val book = bookDao.getBook(bookId) ?: return
        bookDao.delete(bookId)
        contentStore.delete(bookId)
        book.localPath.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).parentFile?.deleteRecursively() }
        }
    }

    override suspend fun setFavorite(bookId: String, favorite: Boolean) {
        bookDao.setFavorite(bookId, favorite)
    }

    override suspend fun reorderBookshelf(bookIds: List<String>) {
        bookIds.distinct().forEachIndexed { order, id -> bookDao.setShelfOrder(id, order) }
    }

    override suspend fun loadChapters(bookId: String): AppResult<List<BookChapter>> = withContext(ioDispatcher) {
        val book = bookDao.getBook(bookId)
            ?: return@withContext AppResult.Failure(AppError("BOOK_NOT_FOUND", "没有找到这本书"))
        contentStore.load(bookId)?.let { return@withContext AppResult.Success(it) }
        if (book.localPath.isNotBlank()) {
            val source = File(book.localPath)
            if (source.exists()) {
                runCatching {
                    val parsed = bookParser.parse(source, source.name) { _, _ -> }
                    contentStore.save(bookId, parsed.chapters)
                    return@withContext AppResult.Success(parsed.chapters)
                }
            }
        }
        AppResult.Failure(AppError("CONTENT_MISSING", "正文索引已丢失，请重新导入这本书"))
    }

    override suspend fun updateReadingProgress(bookId: String, progress: Int, chapterIndex: Int) {
        bookDao.updateProgress(bookId, progress, chapterIndex)
    }

    override suspend fun ensurePresets(): PresetSeedResult = seedPresets.seed()
}
