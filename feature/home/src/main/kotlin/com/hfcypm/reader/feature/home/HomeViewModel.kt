package com.hfcypm.reader.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** UI state for the placeholder home page. Replace with real business state. */
data class HomeUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/**
 * Template ViewModel: inject domain contracts, expose `StateFlow<UiState>`,
 * collect with `repeatOnLifecycle` in the Fragment.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = settingsRepository.settings
        .map { HomeUiState(themeMode = it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
