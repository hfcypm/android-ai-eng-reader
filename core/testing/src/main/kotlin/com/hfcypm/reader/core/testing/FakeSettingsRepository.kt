package com.hfcypm.reader.core.testing

import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [SettingsRepository] for JVM tests. Add fakes for every business repository
 * contract so feature tests never reach for real persistence.
 */
class FakeSettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    val settingsState = MutableStateFlow(initial)

    override val settings: Flow<AppSettings> = settingsState

    override suspend fun setThemeMode(mode: ThemeMode) {
        settingsState.update { it.copy(themeMode = mode) }
    }

    override suspend fun setReaderFontSize(size: Int) {
        settingsState.update { it.copy(readerFontSize = size) }
    }

    override suspend fun setReaderPageTheme(theme: ReaderPageTheme) {
        settingsState.update { it.copy(readerPageTheme = theme) }
    }

    override suspend fun setReaderPageMode(mode: ReaderPageMode) {
        settingsState.update { it.copy(readerPageMode = mode) }
    }

    override suspend fun setVocabularyLevel(level: VocabularyLevel) {
        settingsState.update { it.copy(vocabularyLevel = level) }
    }

    override suspend fun setTtsRate(rate: Float) {
        settingsState.update { it.copy(ttsRate = rate) }
    }
}
