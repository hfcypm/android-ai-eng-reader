package com.hfcypm.reader.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.usecase.DownloadCatalogBookUseCase
import com.hfcypm.reader.core.domain.usecase.ObserveBooksUseCase
import com.hfcypm.reader.core.domain.usecase.SeedPresetsUseCase
import com.hfcypm.reader.core.domain.usecase.SearchCatalogUseCase
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookSource
import com.hfcypm.reader.core.model.CatalogBook
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Rows of the discovery feed: bundled presets first, then Gutendex results. */
sealed interface DiscoveryRow {
    data class Header(val title: String) : DiscoveryRow
    data class Preset(val book: Book) : DiscoveryRow
    data class Remote(val book: CatalogBook) : DiscoveryRow
}

data class DiscoverUiState(
    val query: String = "",
    val searching: Boolean = false,
    val error: String? = null,
    val downloadRunning: Boolean = false,
    val downloadMessage: String = "",
    val downloadPercent: Int = 0,
    val results: List<CatalogBook> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeBooksUseCase: ObserveBooksUseCase,
    private val seedPresetsUseCase: SeedPresetsUseCase,
    private val searchCatalogUseCase: SearchCatalogUseCase,
    private val downloadCatalogBookUseCase: DownloadCatalogBookUseCase,
) : ViewModel() {
    private val presets = observeBooksUseCase()
        .map { books -> books.filter { it.source == BookSource.PRESET } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    val rows: StateFlow<List<DiscoveryRow>> =
        combine(presets, _uiState) { presetBooks, state ->
            buildList {
                if (presetBooks.isNotEmpty()) {
                    add(DiscoveryRow.Header("内置读物"))
                    presetBooks.forEach { add(DiscoveryRow.Preset(it)) }
                }
                if (state.results.isNotEmpty()) {
                    add(DiscoveryRow.Header("Gutendex 搜索结果"))
                    state.results.forEach { add(DiscoveryRow.Remote(it)) }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { seedPresetsUseCase() }
    }

    fun setQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun search() {
        val query = _uiState.value.query.trim()
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(searching = true, error = null) }
            when (val result = searchCatalogUseCase(query)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(searching = false, results = result.data)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(searching = false, error = result.error.message)
                }
            }
        }
    }

    fun download(book: CatalogBook) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(downloadRunning = true, downloadPercent = 0, downloadMessage = "开始下载 ${book.title}", error = null)
            }
            val result = downloadCatalogBookUseCase(book) { progress ->
                _uiState.update {
                    it.copy(downloadPercent = progress.percent, downloadMessage = progress.message)
                }
            }
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(downloadRunning = false, downloadMessage = "《${book.title}》已加入书架")
                    is AppResult.Failure -> it.copy(downloadRunning = false, error = result.error.message)
                }
            }
        }
    }
}
