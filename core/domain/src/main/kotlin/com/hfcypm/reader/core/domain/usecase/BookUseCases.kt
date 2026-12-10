/**
 * BookUseCases.kt — 书籍用例层（core:domain）
 *
 * 职责：对 [BookRepository]/[CatalogRepository] 的能力做面向业务的封装，
 * 统一参数校验（书 id 非空、进度范围钳制等）。每个用例类职责单一，
 * 由 Hilt 注入，ViewModel 只与用例交互。
 */
package com.hfcypm.reader.core.domain.usecase

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.BookRepository
import com.hfcypm.reader.core.domain.repository.CatalogRepository
import com.hfcypm.reader.core.domain.repository.PresetSeedResult
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.CatalogBook
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** 观察书架书籍列表。 */
class ObserveBooksUseCase @Inject constructor(private val repository: BookRepository) {
    operator fun invoke(): Flow<List<Book>> = repository.observeBooks()
}

/** 观察单本书状态。 */
class ObserveBookUseCase @Inject constructor(private val repository: BookRepository) {
    operator fun invoke(bookId: String): Flow<Book?> = repository.observeBook(bookId)
}

/** 加载全书章节列表。 */
class LoadBookChaptersUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String): AppResult<List<BookChapter>> =
        repository.loadChapters(bookId)
}

/** 更新阅读进度（进度钳制到 0-100，章节索引非负）。 */
class UpdateReadingProgressUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String, progress: Int, chapterIndex: Int) {
        require(bookId.isNotBlank()) { "Book id must not be blank" }
        repository.updateReadingProgress(bookId, progress.coerceIn(0, 100), chapterIndex.coerceAtLeast(0))
    }
}

/** 导入本地文档到书架（复制 + 解析 + 入库）。 */
class ImportBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> {
        require(source.isNotBlank()) { "Book source must not be blank" }
        return repository.importBook(source, onProgress)
    }
}

/** 从书架移除书籍。 */
class RemoveBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String) {
        require(bookId.isNotBlank()) { "Book id must not be blank" }
        repository.removeBook(bookId)
    }
}

/** 切换收藏状态（取当前值的反面）。 */
class ToggleFavoriteUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(book: Book) {
        require(book.id.isNotBlank()) { "Book id must not be blank" }
        repository.setFavorite(book.id, !book.isFavorite)
    }
}

/** 搜索 Gutendex 公版书目录。 */
class SearchCatalogUseCase @Inject constructor(private val repository: CatalogRepository) {
    suspend operator fun invoke(query: String): AppResult<List<CatalogBook>> {
        require(query.isNotBlank()) { "Query must not be blank" }
        return repository.search(query.trim())
    }
}

/** 下载目录书籍并导入书架。 */
class DownloadCatalogBookUseCase @Inject constructor(private val repository: CatalogRepository) {
    suspend operator fun invoke(
        book: CatalogBook,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> = repository.download(book, onProgress)
}

/** 安装内置预置书（幂等种子，可安全地每次启动调用）。 */
class SeedPresetsUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(): PresetSeedResult = repository.ensurePresets()
}
