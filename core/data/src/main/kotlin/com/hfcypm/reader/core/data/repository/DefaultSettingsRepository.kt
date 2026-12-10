package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.datastore.ReaderPreferencesDataSource
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DefaultSettingsRepository @Inject constructor(
    private val preferences: ReaderPreferencesDataSource,
) : SettingsRepository {
    override val settings: Flow<AppSettings> = preferences.settings

    override suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    override suspend fun setReaderFontSize(size: Int) = preferences.setReaderFontSize(size)
    override suspend fun setReaderPageTheme(theme: ReaderPageTheme) = preferences.setReaderPageTheme(theme)
    override suspend fun setReaderPageMode(mode: ReaderPageMode) = preferences.setReaderPageMode(mode)
    override suspend fun setVocabularyLevel(level: VocabularyLevel) = preferences.setVocabularyLevel(level)
    override suspend fun setTtsRate(rate: Float) = preferences.setTtsRate(rate)
}
