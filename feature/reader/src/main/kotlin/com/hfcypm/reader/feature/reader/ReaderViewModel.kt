package com.hfcypm.reader.feature.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.domain.levels.WordLevels
import com.hfcypm.reader.core.domain.repository.DictionaryRepository
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.domain.repository.TranslateRepository
import com.hfcypm.reader.core.domain.repository.WordBookRepository
import com.hfcypm.reader.core.domain.usecase.LoadBookChaptersUseCase
import com.hfcypm.reader.core.domain.usecase.ObserveBookUseCase
import com.hfcypm.reader.core.domain.usecase.UpdateReadingProgressUseCase
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.core.model.WordEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

data class ReaderUiState(
    val book: Book? = null,
    val chapters: List<BookChapter> = emptyList(),
    val currentChapterIndex: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val fontSize: Int = 18,
    val pageTheme: ReaderPageTheme = ReaderPageTheme.PAPER,
    val pageMode: ReaderPageMode = ReaderPageMode.SIMULATION,
) {
    val currentChapter: BookChapter? get() = chapters.getOrNull(currentChapterIndex)
    val overallProgress: Int
        get() = if (chapters.isEmpty()) 0 else ((currentChapterIndex + 1) * 100f / chapters.size).roundToInt()
}

/** State of the tap-to-look-up half-sheet. All dictionary fields resolve locally. */
data class WordLookupUiState(
    val word: String = "",
    val sentence: String = "",
    val entry: WordEntry? = null,
    val sentenceTranslation: String? = null,
    val saved: Boolean = false,
    val visible: Boolean = false,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeBookUseCase: ObserveBookUseCase,
    private val loadBookChaptersUseCase: LoadBookChaptersUseCase,
    private val updateReadingProgressUseCase: UpdateReadingProgressUseCase,
    private val settingsRepository: SettingsRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordBookRepository: WordBookRepository,
    private val translateRepository: TranslateRepository,
) : ViewModel() {
    private val bookId: String = checkNotNull(savedStateHandle[ReaderActivity.EXTRA_BOOK_ID])
    private var initializedPosition = false
    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _lookup = MutableStateFlow(WordLookupUiState())
    val lookup: StateFlow<WordLookupUiState> = _lookup.asStateFlow()

    /** Words above the learner's level in the current chapter (生词透视). */
    private val _highlightWords = MutableStateFlow<Set<String>>(emptySet())
    val highlightWords: StateFlow<Set<String>> = _highlightWords.asStateFlow()

    private var vocabularyLevel: VocabularyLevel = VocabularyLevel.CET4
    private var ttsRate: Float = 1.0f

    init {
        viewModelScope.launch {
            observeBookUseCase(bookId).collect { book ->
                _uiState.update { it.copy(book = book) }
                if (book != null && !initializedPosition) {
                    initializedPosition = true
                    _uiState.update { it.copy(currentChapterIndex = book.lastReadChapter.coerceAtLeast(0)) }
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                ttsRate = settings.ttsRate
                val levelChanged = vocabularyLevel != settings.vocabularyLevel
                vocabularyLevel = settings.vocabularyLevel
                _uiState.update {
                    it.copy(
                        fontSize = settings.readerFontSize,
                        pageTheme = settings.readerPageTheme,
                        pageMode = settings.readerPageMode,
                    )
                }
                if (levelChanged) computeHighlights()
            }
        }
        viewModelScope.launch {
            when (val result = loadBookChaptersUseCase(bookId)) {
                is AppResult.Success -> _uiState.update {
                    val chapter = it.currentChapterIndex.coerceIn(0, result.data.lastIndex.coerceAtLeast(0))
                    it.copy(chapters = result.data, currentChapterIndex = chapter, isLoading = false, error = null)
                }.also { computeHighlights() }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.error.message)
                }
            }
        }
    }

    fun selectChapter(index: Int) {
        if (index !in _uiState.value.chapters.indices) return
        _uiState.update { it.copy(currentChapterIndex = index) }
        saveProgress()
        computeHighlights()
    }

    fun nextChapter() = selectChapter(_uiState.value.currentChapterIndex + 1)

    fun previousChapter() = selectChapter(_uiState.value.currentChapterIndex - 1)

    fun onScrollFraction(fraction: Float) {
        val state = _uiState.value
        if (state.chapters.isEmpty()) return
        val chapterProgress = (state.currentChapterIndex + fraction.coerceIn(0f, 1f)) / state.chapters.size
        val progress = (chapterProgress * 100).roundToInt().coerceIn(0, 100)
        _uiState.update { it.copy(book = it.book?.copy(progress = progress)) }
    }

    fun onPageFraction(chapterIndex: Int, fraction: Float) {
        val state = _uiState.value
        if (state.chapters.isEmpty()) return
        val safeChapter = chapterIndex.coerceIn(0, state.chapters.lastIndex)
        val chapterProgress = (safeChapter + fraction.coerceIn(0f, 1f)) / state.chapters.size
        val progress = (chapterProgress * 100).roundToInt().coerceIn(0, 100)
        _uiState.update { it.copy(book = it.book?.copy(progress = progress)) }
    }

    fun saveProgress() {
        val state = _uiState.value
        val book = state.book ?: return
        viewModelScope.launch {
            updateReadingProgressUseCase(book.id, book.progress, state.currentChapterIndex)
        }
    }

    fun changeFontSize(delta: Int) {
        val target = (_uiState.value.fontSize + delta).coerceIn(15, 28)
        viewModelScope.launch { settingsRepository.setReaderFontSize(target) }
    }

    fun setPageTheme(theme: ReaderPageTheme) {
        viewModelScope.launch { settingsRepository.setReaderPageTheme(theme) }
    }

    fun setPageMode(mode: ReaderPageMode) {
        viewModelScope.launch { settingsRepository.setReaderPageMode(mode) }
    }

    // --- Tap-to-look-up -------------------------------------------------

    fun onWordTapped(word: String, sentence: String) {
        val clean = word.trim().trim('.', ',', '!', '?', ';', ':', '"', '\'', '(', ')').lowercase()
        if (clean.isBlank()) return
        _lookup.update {
            WordLookupUiState(word = clean, sentence = sentence, visible = true)
        }
        viewModelScope.launch {
            val result = dictionaryRepository.lookup(clean)
            val entry = (result as? AppResult.Success)?.data
            val saved = wordBookRepository.find(clean) != null
            _lookup.update { it.copy(entry = entry, saved = saved) }
        }
    }

    fun translateSentence() {
        val sentence = _lookup.value.sentence
        if (sentence.isBlank()) return
        viewModelScope.launch {
            when (val result = translateRepository.translate(sentence)) {
                is AppResult.Success -> _lookup.update { it.copy(sentenceTranslation = result.data) }
                is AppResult.Failure -> _lookup.update { it.copy(sentenceTranslation = null) }
            }
        }
    }

    fun addLookedUpWord() {
        val state = _lookup.value
        if (state.word.isBlank() || state.saved) return
        viewModelScope.launch {
            val title = _uiState.value.book?.title.orEmpty()
            if (wordBookRepository.addWord(state.word, state.sentence, title) is AppResult.Success) {
                _lookup.update { it.copy(saved = true) }
            }
        }
    }

    fun dismissLookup() {
        _lookup.update { it.copy(visible = false) }
    }

    fun speakWord(): String = _lookup.value.word

    fun speakSentence(): String = _lookup.value.sentence

    fun currentTtsRate(): Float = ttsRate

    fun currentPageBodyForSpeak(): String = _uiState.value.currentChapter?.content.orEmpty()

    // --- Graded highlighting --------------------------------------------

    private fun computeHighlights() {
        val chapter = _uiState.value.currentChapter ?: return
        val level = vocabularyLevel
        viewModelScope.launch {
            val words = chapter.content
                .split(Regex("\\s+"))
                .map { it.trim().lowercase().trim('.', ',', '!', '?', ';', ':', '"', '\'', '(', ')') }
                .filter { it.length in 2..24 && it.all { c -> c in 'a'..'z' || c == '-' || c == '\'' } }
                .toSet()
            val entries = dictionaryRepository.lookupAll(words)
            val above = entries.filterValues { WordLevels.isAboveLevel(it, level) }.keys
            _highlightWords.value = above
        }
    }
}
