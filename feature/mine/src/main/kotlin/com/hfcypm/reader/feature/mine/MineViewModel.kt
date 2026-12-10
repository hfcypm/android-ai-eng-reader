package com.hfcypm.reader.feature.mine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UI state for the placeholder mine page. Replace with real business state. */
data class MineUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/**
 * Template ViewModel with both read and write paths:
 * observe domain flows for state, call domain contracts for user actions.
 */
@HiltViewModel
class MineViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val uiState: StateFlow<MineUiState> = settingsRepository.settings
        .map { MineUiState(themeMode = it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MineUiState())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }
}
