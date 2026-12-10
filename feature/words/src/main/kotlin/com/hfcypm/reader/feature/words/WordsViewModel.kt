package com.hfcypm.reader.feature.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.usecase.ObserveWordBookUseCase
import com.hfcypm.reader.core.domain.usecase.RemoveWordUseCase
import com.hfcypm.reader.core.domain.usecase.ReviewWordUseCase
import com.hfcypm.reader.core.model.ReviewGrade
import com.hfcypm.reader.core.model.UserWord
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

data class ReviewUiState(
    val active: Boolean = false,
    val queue: List<UserWord> = emptyList(),
    val index: Int = 0,
    val revealed: Boolean = false,
    val finished: Boolean = false,
) {
    val current: UserWord? get() = queue.getOrNull(index)
    val remaining: Int get() = (queue.size - index).coerceAtLeast(0)
}

@HiltViewModel
class WordsViewModel @Inject constructor(
    observeWordBookUseCase: ObserveWordBookUseCase,
    private val reviewWordUseCase: ReviewWordUseCase,
    private val removeWordUseCase: RemoveWordUseCase,
) : ViewModel() {
    val words: StateFlow<List<UserWord>> = observeWordBookUseCase()
        .map { list -> list.sortedByDescending { it.addedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dueCount: StateFlow<Int> = observeWordBookUseCase()
        .map { list -> list.count { it.isDue() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _review = MutableStateFlow(ReviewUiState())
    val review: StateFlow<ReviewUiState> = _review.asStateFlow()

    fun startReview() {
        val due = words.value.filter { it.isDue() }.shuffled()
        _review.value = ReviewUiState(active = true, queue = due, finished = due.isEmpty())
    }

    fun reveal() {
        _review.update { it.copy(revealed = true) }
    }

    fun gradeCurrent(grade: ReviewGrade) {
        val current = _review.value.current ?: return
        viewModelScope.launch { reviewWordUseCase(current.word, grade) }
        _review.update {
            val next = it.index + 1
            it.copy(index = next, revealed = false, finished = next >= it.queue.size)
        }
    }

    fun dismissReview() {
        _review.value = ReviewUiState()
    }

    fun remove(word: String) {
        viewModelScope.launch { removeWordUseCase(word) }
    }

    private fun UserWord.isDue(): Boolean = dueAt <= System.currentTimeMillis()
}
