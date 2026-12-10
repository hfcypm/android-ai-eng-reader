/**
 * BookshelfViewModel.kt — 书架页 ViewModel（feature:bookshelf）
 *
 * 职责：观察书架书籍列表、处理本地导入（进度回传）、移除书籍，
 * 并在初始化时幂等安装内置预置书（失败时把诊断信息写入
 * [BookshelfUiState.seedMessage]，展示在空态上）。
 */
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

/** 书架页 UI 状态：导入进度/错误 + 预置书安装诊断。 */
data class BookshelfUiState(
    val isLoading: Boolean = true,
    val importRunning: Boolean = false,
    val importMessage: String = "",
    val importPercent: Int = 0,
    val error: String? = null,
    /** 内置预置书安装失败时展示在空态上的诊断信息。 */
    val seedMessage: String? = null,
)

/** 书架页 ViewModel。 */
@HiltViewModel
class BookshelfViewModel @Inject constructor(
    observeBooksUseCase: ObserveBooksUseCase,
    private val importBookUseCase: ImportBookUseCase,
    private val removeBookUseCase: RemoveBookUseCase,
    private val seedPresetsUseCase: SeedPresetsUseCase,
) : ViewModel() {

    /** 书架书籍流（按导入时间倒序）。 */
    val books: StateFlow<List<Book>> = observeBooksUseCase()
        .map { list -> list.sortedByDescending { it.importedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** UI 状态流。 */
    private val _uiState = MutableStateFlow(BookshelfUiState())
    val uiState: StateFlow<BookshelfUiState> = _uiState.asStateFlow()

    init {
        // 幂等安装内置读物：跳过已装的、修复残缺安装，每次启动都可安全执行。
        viewModelScope.launch {
            val result = seedPresetsUseCase()
            if (!result.ok) {
                val message = result.error?.let { "内置读物安装失败：$it" }
                    ?: "内置读物安装不完整（失败 ${result.failed} 本），重新打开应用可重试"
                _uiState.update { it.copy(seedMessage = message) }
            }
        }
    }

    /** 从 SAF Uri 导入文档（进度实时回传到 UI 状态）。 */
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

    /** 移除书籍。 */
    fun remove(book: Book) {
        viewModelScope.launch { removeBookUseCase(book.id) }
    }
}
