package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.CatalogBook
import kotlinx.coroutines.flow.Flow

/** Local bookshelf: imported, downloaded and preset books. */
interface BookRepository {
    fun observeBooks(): Flow<List<Book>>
    fun observeBook(bookId: String): Flow<Book?>

    /** Copies a document into app-private storage and parses it into normalized chapters. */
    suspend fun importBook(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book>

    suspend fun removeBook(bookId: String)
    suspend fun setFavorite(bookId: String, favorite: Boolean)
    suspend fun reorderBookshelf(bookIds: List<String>)
    suspend fun loadChapters(bookId: String): AppResult<List<BookChapter>>
    suspend fun updateReadingProgress(bookId: String, progress: Int, chapterIndex: Int)

    /** Replaces the shelf with bundled preset books on first launch only. */
    suspend fun seedPresetsIfEmpty()
}

/** Remote public-domain catalog (Gutendex / Project Gutenberg). */
interface CatalogRepository {
    suspend fun search(query: String): AppResult<List<CatalogBook>>

    /** Downloads the catalog book's text and imports it onto the shelf. */
    suspend fun download(
        book: CatalogBook,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book>
}
