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

class ObserveBooksUseCase @Inject constructor(private val repository: BookRepository) {
    operator fun invoke(): Flow<List<Book>> = repository.observeBooks()
}

class ObserveBookUseCase @Inject constructor(private val repository: BookRepository) {
    operator fun invoke(bookId: String): Flow<Book?> = repository.observeBook(bookId)
}

class LoadBookChaptersUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String): AppResult<List<BookChapter>> =
        repository.loadChapters(bookId)
}

class UpdateReadingProgressUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String, progress: Int, chapterIndex: Int) {
        require(bookId.isNotBlank()) { "Book id must not be blank" }
        repository.updateReadingProgress(bookId, progress.coerceIn(0, 100), chapterIndex.coerceAtLeast(0))
    }
}

class ImportBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> {
        require(source.isNotBlank()) { "Book source must not be blank" }
        return repository.importBook(source, onProgress)
    }
}

class RemoveBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: String) {
        require(bookId.isNotBlank()) { "Book id must not be blank" }
        repository.removeBook(bookId)
    }
}

class ToggleFavoriteUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(book: Book) {
        require(book.id.isNotBlank()) { "Book id must not be blank" }
        repository.setFavorite(book.id, !book.isFavorite)
    }
}

class SearchCatalogUseCase @Inject constructor(private val repository: CatalogRepository) {
    suspend operator fun invoke(query: String): AppResult<List<CatalogBook>> {
        require(query.isNotBlank()) { "Query must not be blank" }
        return repository.search(query.trim())
    }
}

class DownloadCatalogBookUseCase @Inject constructor(private val repository: CatalogRepository) {
    suspend operator fun invoke(
        book: CatalogBook,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book> = repository.download(book, onProgress)
}

/** Seeds the bundled preset readers on first launch. */
class SeedPresetsUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(): PresetSeedResult = repository.ensurePresets()
}
