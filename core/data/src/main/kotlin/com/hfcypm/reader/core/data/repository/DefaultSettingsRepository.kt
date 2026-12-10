/**
 * DefaultSettingsRepository.kt — 设置仓储实现（core:data）
 *
 * 职责：实现 [SettingsRepository] 契约，读写委托给
 * core:datastore 的 [ReaderPreferencesDataSource]（DataStore 持久化）。
 */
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

/** 设置仓储默认实现（DataStore 委托）。 */
class DefaultSettingsRepository @Inject constructor(
    private val preferences: ReaderPreferencesDataSource,
) : SettingsRepository {

    /** 设置变更流。 */
    override val settings: Flow<AppSettings> = preferences.settings

    /** 设置主题模式。 */
    override suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    /** 设置阅读字号。 */
    override suspend fun setReaderFontSize(size: Int) = preferences.setReaderFontSize(size)

    /** 设置阅读页背景。 */
    override suspend fun setReaderPageTheme(theme: ReaderPageTheme) = preferences.setReaderPageTheme(theme)

    /** 设置翻页方式。 */
    override suspend fun setReaderPageMode(mode: ReaderPageMode) = preferences.setReaderPageMode(mode)

    /** 设置词汇等级。 */
    override suspend fun setVocabularyLevel(level: VocabularyLevel) = preferences.setVocabularyLevel(level)

    /** 设置 TTS 语速。 */
    override suspend fun setTtsRate(rate: Float) = preferences.setTtsRate(rate)
}
