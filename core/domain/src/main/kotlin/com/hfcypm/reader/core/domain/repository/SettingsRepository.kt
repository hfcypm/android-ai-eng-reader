package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Feature modules depend on these contracts only; implementations live in :core:data.
 *
 * Add business repositories here as plain Kotlin interfaces and bind their default
 * implementations in :core:data. Never expose Room, DataStore or network types upward.
 */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
}
