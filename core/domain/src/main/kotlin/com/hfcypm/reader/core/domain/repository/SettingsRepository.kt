package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import kotlinx.coroutines.flow.Flow

/**
 * Feature modules depend on these contracts only; implementations live in :core:data.
 * Never expose Room, DataStore or network types upward.
 */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReaderFontSize(size: Int)
    suspend fun setReaderPageTheme(theme: ReaderPageTheme)
    suspend fun setReaderPageMode(mode: ReaderPageMode)
    suspend fun setVocabularyLevel(level: VocabularyLevel)
    suspend fun setTtsRate(rate: Float)
}
