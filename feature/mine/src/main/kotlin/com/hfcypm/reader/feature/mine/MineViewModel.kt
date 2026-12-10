package com.hfcypm.reader.feature.mine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MineViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    /**
     * Null until the first real emission — the placeholder [AppSettings] default must never
     * reach the UI, or the RadioGroup feedback loop would write it back over user preferences.
     */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setVocabularyLevel(level: VocabularyLevel) {
        viewModelScope.launch { settingsRepository.setVocabularyLevel(level) }
    }

    fun setTtsRate(rate: Float) {
        viewModelScope.launch { settingsRepository.setTtsRate(rate) }
    }

    fun setFontSize(size: Int) {
        viewModelScope.launch { settingsRepository.setReaderFontSize(size) }
    }
}
