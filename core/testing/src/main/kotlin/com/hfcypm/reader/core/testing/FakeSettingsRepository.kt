/**
 * FakeSettingsRepository.kt — 设置仓储内存假实现（core:testing）
 *
 * 职责：JVM 测试用的内存版 [SettingsRepository]，用 MutableStateFlow
 * 模拟持久化。每个业务仓储契约都应配有对应 Fake，
 * 让功能模块测试永不触碰真实持久化层。
 */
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
 * 内存版 [SettingsRepository]（JVM 测试用）。
 * 为每个业务仓储契约都提供 Fake，功能测试不触碰真实持久化。
 */
class FakeSettingsRepository(
    /** 初始设置值。 */
    initial: AppSettings = AppSettings(),
) : SettingsRepository {

    /** 可直接断言/注入的可变设置状态。 */
    val settingsState = MutableStateFlow(initial)

    /** 设置变更流。 */
    override val settings: Flow<AppSettings> = settingsState

    /** 设置主题模式。 */
    override suspend fun setThemeMode(mode: ThemeMode) {
        settingsState.update { it.copy(themeMode = mode) }
    }

    /** 设置阅读字号。 */
    override suspend fun setReaderFontSize(size: Int) {
        settingsState.update { it.copy(readerFontSize = size) }
    }

    /** 设置阅读页背景。 */
    override suspend fun setReaderPageTheme(theme: ReaderPageTheme) {
        settingsState.update { it.copy(readerPageTheme = theme) }
    }

    /** 设置翻页方式。 */
    override suspend fun setReaderPageMode(mode: ReaderPageMode) {
        settingsState.update { it.copy(readerPageMode = mode) }
    }

    /** 设置词汇等级。 */
    override suspend fun setVocabularyLevel(level: VocabularyLevel) {
        settingsState.update { it.copy(vocabularyLevel = level) }
    }

    /** 设置 TTS 语速。 */
    override suspend fun setTtsRate(rate: Float) {
        settingsState.update { it.copy(ttsRate = rate) }
    }
}
