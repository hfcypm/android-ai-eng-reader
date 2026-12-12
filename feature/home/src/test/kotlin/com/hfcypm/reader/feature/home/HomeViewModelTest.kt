/**
 * HomeViewModelTest.kt — 发现页 ViewModel 单元测试
 *
 * 信息流组合、搜索与下载状态流转。
 */
package com.hfcypm.reader.feature.home

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.repository.BookRepository
import com.hfcypm.reader.core.domain.repository.CatalogRepository
import com.hfcypm.reader.core.domain.repository.PresetSeedResult
import com.hfcypm.reader.core.domain.usecase.DownloadCatalogBookUseCase
import com.hfcypm.reader.core.domain.usecase.ObserveBooksUseCase
import com.hfcypm.reader.core.domain.usecase.SeedPresetsUseCase
import com.hfcypm.reader.core.domain.usecase.SearchCatalogUseCase
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.CatalogBook
import com.hfcypm.reader.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private class FakeBookRepository : BookRepository {
        var seeded = false
        val booksState = MutableStateFlow<List<Book>>(emptyList())
        override fun observeBooks(): Flow<List<Book>> = booksState
        override fun observeBook(bookId: String): Flow<Book?> = MutableStateFlow(null)
        override suspend fun importBook(source: String, onProgress: (BookImportProgress) -> Unit): AppResult<Book> =
            AppResult.Failure(com.hfcypm.reader.core.common.result.AppError("UNSUPPORTED", "not needed"))
        override suspend fun removeBook(bookId: String) = Unit
        override suspend fun setFavorite(bookId: String, favorite: Boolean) = Unit
        override suspend fun reorderBookshelf(bookIds: List<String>) = Unit
        override suspend fun loadChapters(bookId: String): AppResult<List<BookChapter>> =
            AppResult.Success(emptyList())
        override suspend fun updateReadingProgress(bookId: String, progress: Int, chapterIndex: Int) = Unit
        override suspend fun ensurePresets(): PresetSeedResult {
            seeded = true
            return PresetSeedResult(installed = 3, skipped = 0, failed = 0)
        }
    }

    private class FakeCatalogRepository(
        private val results: List<CatalogBook> = emptyList(),
    ) : CatalogRepository {
        var searched = ""
        override suspend fun search(query: String): AppResult<List<CatalogBook>> {
            searched = query
            return AppResult.Success(results)
        }

        override suspend fun download(book: CatalogBook, onProgress: (BookImportProgress) -> Unit): AppResult<Book> =
            AppResult.Success(Book(id = "d1", title = book.title, author = book.author, summary = ""))
    }

    private fun catalogBook(id: String) = CatalogBook(
        catalogId = id,
        title = "Title $id",
        author = "Author",
        summary = "",
        downloadUrl = "https://example.invalid/$id",
        format = "TXT",
        downloadCount = 1,
    )

    private fun viewModel(
        books: FakeBookRepository = FakeBookRepository(),
        catalog: FakeCatalogRepository = FakeCatalogRepository(),
    ) = HomeViewModel(
        observeBooksUseCase = ObserveBooksUseCase(books),
        seedPresetsUseCase = SeedPresetsUseCase(books),
        searchCatalogUseCase = SearchCatalogUseCase(catalog),
        downloadCatalogBookUseCase = DownloadCatalogBookUseCase(catalog),
    )

    @Test
    fun `init seeds presets on first launch`() = runTest(dispatcherRule.testDispatcher) {
        val books = FakeBookRepository()
        viewModel(books = books)
        advanceUntilIdle()
        assertTrue(books.seeded)
    }

    @Test
    fun `search publishes catalog results as discovery rows`() = runTest(dispatcherRule.testDispatcher) {
        val catalog = FakeCatalogRepository(listOf(catalogBook("a")))
        val viewModel = viewModel(catalog = catalog)
        viewModel.setQuery("alice")
        viewModel.search()
        advanceUntilIdle()
        val rows = viewModel.rows.first { rows -> rows.any { it is DiscoveryRow.Remote } }
        assertTrue(rows.any { it is DiscoveryRow.Remote && it.book.catalogId == "a" })
        assertEquals("alice", catalog.searched)
    }

    @Test
    fun `download stores the book and reports progress`() = runTest(dispatcherRule.testDispatcher) {
        val viewModel = viewModel(catalog = FakeCatalogRepository())
        viewModel.download(catalogBook("b"))
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(false, state.downloadRunning)
        assertTrue(state.downloadMessage.contains("已加入书架"))
    }
}
