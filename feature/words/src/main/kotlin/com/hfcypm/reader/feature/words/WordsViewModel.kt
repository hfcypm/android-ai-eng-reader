/**
 * WordsViewModel.kt — 生词本页 ViewModel（feature:words）
 *
 * 职责：观察生词列表与到期复习数，驱动 SM-2 翻卡复习会话
 *（开始/翻面/评分/结束），以及移除生词。
 */
package com.hfcypm.reader.feature.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/** 翻卡复习会话状态。 */
data class ReviewUiState(
    val active: Boolean = false,        // 会话是否进行中
    val queue: List<UserWord> = emptyList(), // 本次复习队列
    val index: Int = 0,                 // 当前卡片下标
    val revealed: Boolean = false,      // 是否已翻面显示释义
    val finished: Boolean = false,      // 是否复习完毕
) {
    /** 当前卡片。 */
    val current: UserWord? get() = queue.getOrNull(index)

    /** 剩余卡片数。 */
    val remaining: Int get() = (queue.size - index).coerceAtLeast(0)
}

/** 生词本页 ViewModel。 */
@HiltViewModel
class WordsViewModel @Inject constructor(
    observeWordBookUseCase: ObserveWordBookUseCase,
    private val reviewWordUseCase: ReviewWordUseCase,
    private val removeWordUseCase: RemoveWordUseCase,
) : ViewModel() {

    /** 生词列表流（按收录时间倒序）。 */
    val words: StateFlow<List<UserWord>> = observeWordBookUseCase()
        .map { list -> list.sortedByDescending { it.addedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 到期待复习词数。 */
    val dueCount: StateFlow<Int> = observeWordBookUseCase()
        .map { list -> list.count { it.isDue() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** 复习会话状态流。 */
    private val _review = MutableStateFlow(ReviewUiState())
    val review: StateFlow<ReviewUiState> = _review.asStateFlow()

    /** 开始复习：到期词随机打乱入队。 */
    fun startReview() {
        val due = words.value.filter { it.isDue() }.shuffled()
        _review.value = ReviewUiState(active = true, queue = due, finished = due.isEmpty())
    }

    /** 翻面显示释义。 */
    fun reveal() {
        _review.update { it.copy(revealed = true) }
    }

    /** 给当前卡片评分（SM-2 计算异步持久化）并前进到下一张。 */
    fun gradeCurrent(grade: ReviewGrade) {
        val current = _review.value.current ?: return
        viewModelScope.launch { reviewWordUseCase(current.word, grade) }
        _review.update {
            val next = it.index + 1
            it.copy(index = next, revealed = false, finished = next >= it.queue.size)
        }
    }

    /** 结束复习会话。 */
    fun dismissReview() {
        _review.value = ReviewUiState()
    }

    /** 移除生词。 */
    fun remove(word: String) {
        viewModelScope.launch { removeWordUseCase(word) }
    }

    /** 单词是否到期（到期时间不晚于当前）。 */
    private fun UserWord.isDue(): Boolean = dueAt <= System.currentTimeMillis()
}
