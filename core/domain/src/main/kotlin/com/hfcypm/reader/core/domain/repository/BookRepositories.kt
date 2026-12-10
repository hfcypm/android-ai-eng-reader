package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.CatalogBook
import kotlinx.coroutines.flow.Flow

/** Outcome of installing the bundled preset readers. Seeding is idempotent per book. */
data class PresetSeedResult(
    val installed: Int,
    val skipped: Int,
    val failed: Int,
    val error: String? = null,
) {
    val ok: Boolean get() = error == null && failed == 0
}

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

    /**
     * Ensures every bundled preset book is installed (idempotent, stable ids).
     * Safe to call on every launch: already-installed presets are skipped, so a
     * partial or corrupted earlier install self-heals instead of being skipped.
     */
    suspend fun ensurePresets(): PresetSeedResult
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
