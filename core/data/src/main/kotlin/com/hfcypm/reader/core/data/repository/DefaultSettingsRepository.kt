package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.datastore.ReaderPreferencesDataSource
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DefaultSettingsRepository @Inject constructor(
    private val preferences: ReaderPreferencesDataSource,
) : SettingsRepository {
    override val settings: Flow<AppSettings> = preferences.settings
    override suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
}
