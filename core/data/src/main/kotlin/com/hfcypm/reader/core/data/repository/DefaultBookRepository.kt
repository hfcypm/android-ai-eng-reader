/**
 * DefaultBookRepository.kt — 书架仓储实现（core:data）
 *
 * 职责：实现 [BookRepository] 契约——书籍的观察、导入、删除、
 * 收藏、排序、章节加载与预置书种子。正文由 [BookContentStore]
 * 以文件形式保存；正文索引丢失时可从源文件重新解析（自愈）。
 */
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

/** 书架仓储默认实现。 */
class DefaultBookRepository @Inject constructor(
    private val bookDao: BookDao,
    private val bookImporter: BookImporter,
    private val seedPresets: SeedPresets,
    private val bookParser: LocalBookParser,
    private val contentStore: BookContentStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BookRepository {

    /** 观察书架书籍流（实体映射为领域模型）。 */
    override fun observeBooks(): Flow<List<Book>> =
        bookDao.observeShelfBooks().map { entities -> entities.map(BookEntity::toDomain) }

    /** 观察单本书状态流。 */
    override fun observeBook(bookId: String): Flow<Book?> =
        bookDao.observeBook(bookId).map { it?.toDomain() }

    /** 从 Uri/路径导入文档（复制 + 解析 + 入库）。 */
    override suspend fun importBook(
        source: String,
        onProgress: (BookImportProgress) -> Unit,
    ): AppResult<Book> = bookImporter.importFromUri(source, onProgress)

    /** 移除书籍：删数据库记录 + 正文索引 + 源文件目录。 */
    override suspend fun removeBook(bookId: String) {
        val book = bookDao.getBook(bookId) ?: return
        bookDao.delete(bookId)
        contentStore.delete(bookId)
        // 顺带清理导入时复制的源文件目录
        book.localPath.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).parentFile?.deleteRecursively() }
        }
    }

    /** 设置/取消收藏。 */
    override suspend fun setFavorite(bookId: String, favorite: Boolean) {
        bookDao.setFavorite(bookId, favorite)
    }

    /** 按 id 列表顺序写回书架排序权重。 */
    override suspend fun reorderBookshelf(bookIds: List<String>) {
        bookIds.distinct().forEachIndexed { order, id -> bookDao.setShelfOrder(id, order) }
    }

    /**
     * 加载章节列表，带两级自愈：
     * 1. 优先读正文索引 JSON（contentStore）；
     * 2. 索引丢失且源文件仍在时，重新解析并写回索引。
     */
    override suspend fun loadChapters(bookId: String): AppResult<List<BookChapter>> = withContext(ioDispatcher) {
        val book = bookDao.getBook(bookId)
            ?: return@withContext AppResult.Failure(AppError("BOOK_NOT_FOUND", "没有找到这本书"))
        // 一级：正文索引命中
        contentStore.load(bookId)?.let { return@withContext AppResult.Success(it) }
        // 二级：从源文件重新解析（自愈）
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

    /** 更新阅读进度。 */
    override suspend fun updateReadingProgress(bookId: String, progress: Int, chapterIndex: Int) {
        bookDao.updateProgress(bookId, progress, chapterIndex)
    }

    /** 幂等安装内置预置书。 */
    override suspend fun ensurePresets(): PresetSeedResult = seedPresets.seed()
}
