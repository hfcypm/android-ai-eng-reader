package com.hfcypm.reader.feature.bookshelf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.usecase.ImportBookUseCase
import com.hfcypm.reader.core.domain.usecase.ObserveBooksUseCase
import com.hfcypm.reader.core.domain.usecase.RemoveBookUseCase
import com.hfcypm.reader.core.domain.usecase.SeedPresetsUseCase
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookImportProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookshelfUiState(
    val isLoading: Boolean = true,
    val importRunning: Boolean = false,
    val importMessage: String = "",
    val importPercent: Int = 0,
    val error: String? = null,
    /** Diagnosis shown in the empty state when bundled presets failed to install. */
    val seedMessage: String? = null,
)

@HiltViewModel
class BookshelfViewModel @Inject constructor(
    observeBooksUseCase: ObserveBooksUseCase,
    private val importBookUseCase: ImportBookUseCase,
    private val removeBookUseCase: RemoveBookUseCase,
    private val seedPresetsUseCase: SeedPresetsUseCase,
) : ViewModel() {
    val books: StateFlow<List<Book>> = observeBooksUseCase()
        .map { list -> list.sortedByDescending { it.importedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(BookshelfUiState())
    val uiState: StateFlow<BookshelfUiState> = _uiState.asStateFlow()

    init {
        // Idempotent install of the bundled readers: skips installed books and
        // repairs a partial install on every launch.
        viewModelScope.launch {
            val result = seedPresetsUseCase()
            if (!result.ok) {
                val message = result.error?.let { "内置读物安装失败：$it" }
                    ?: "内置读物安装不完整（失败 ${result.failed} 本），重新打开应用可重试"
                _uiState.update { it.copy(seedMessage = message) }
            }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(importRunning = true, importPercent = 0, importMessage = "", error = null) }
            val result = importBookUseCase(uri.toString()) { progress ->
                _uiState.update {
                    it.copy(importPercent = progress.percent, importMessage = progress.message)
                }
            }
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(importRunning = false)
                    is AppResult.Failure -> it.copy(importRunning = false, error = result.error.message)
                }
            }
        }
    }

    fun remove(book: Book) {
        viewModelScope.launch { removeBookUseCase(book.id) }
    }
}
