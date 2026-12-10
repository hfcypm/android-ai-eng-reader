/**
 * HomeViewModel.kt — 发现页 ViewModel（feature:home）
 *
 * 职责：组合发现页信息流（内置预置书 + Gutendex 搜索结果）、
 * 处理搜索与下载（进度回传），并在初始化时幂等安装预置书。
 */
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

/** 发现页信息流行：先内置预置书分区，后 Gutendex 搜索结果分区。 */
sealed interface DiscoveryRow {

    /** 分区标题行。 */
    data class Header(val title: String) : DiscoveryRow

    /** 预置书行（已上架，点击阅读）。 */
    data class Preset(val book: Book) : DiscoveryRow

    /** 目录书行（点击下载）。 */
    data class Remote(val book: CatalogBook) : DiscoveryRow
}

/** 发现页 UI 状态：搜索词/结果/错误 + 下载进度。 */
data class DiscoverUiState(
    val query: String = "",
    val searching: Boolean = false,
    val error: String? = null,
    val downloadRunning: Boolean = false,
    val downloadMessage: String = "",
    val downloadPercent: Int = 0,
    val results: List<CatalogBook> = emptyList(),
)

/** 发现页 ViewModel。 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    observeBooksUseCase: ObserveBooksUseCase,
    private val seedPresetsUseCase: SeedPresetsUseCase,
    private val searchCatalogUseCase: SearchCatalogUseCase,
    private val downloadCatalogBookUseCase: DownloadCatalogBookUseCase,
) : ViewModel() {

    /** 预置书流（只保留 PRESET 来源）。 */
    private val presets = observeBooksUseCase()
        .map { books -> books.filter { it.source == BookSource.PRESET } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** UI 状态流。 */
    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    /** 信息流组合：预置书分区 + 搜索结果分区。 */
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
        // 幂等安装预置书（首页推荐区直接展示）
        viewModelScope.launch { seedPresetsUseCase() }
    }

    /** 更新搜索词。 */
    fun setQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    /** 执行 Gutendex 搜索。 */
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

    /** 下载目录书并导入书架（进度实时回传）。 */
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
