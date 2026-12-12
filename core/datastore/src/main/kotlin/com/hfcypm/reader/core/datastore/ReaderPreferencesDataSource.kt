/**
 * ReaderPreferencesDataSource.kt — 设置持久化数据源（core:datastore）
 *
 * 职责：基于 Preferences DataStore（reader_preferences）持久化应用设置：
 * 主题、字号、阅读页背景、翻页方式、词汇等级、TTS 语速。
 * 枚举以字符串名存储，读取时容错还原（非法值回退默认值）；
 * 数值读写均做范围钳制。
 */
package com.hfcypm.reader.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** 应用级 DataStore 单例（每个进程仅初始化一次）。 */
private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_preferences")

/** Preferences 持久化的设置数据源；业务偏好可在此扩展。 */
@Singleton
class ReaderPreferencesDataSource @Inject constructor(
    @ApplicationContext context: Context,
) {
    /** DataStore 句柄。 */
    private val store = context.readerDataStore

    /** 设置变更流：偏好键值 → [AppSettings] 领域模型（读取时钳制范围）。 */
    val settings: Flow<AppSettings> = store.data.map { prefs ->
        AppSettings(
            themeMode = prefs[KEY_THEME].toEnum(ThemeMode.SYSTEM),
            readerFontSize = (prefs[KEY_FONT_SIZE] ?: 18).coerceIn(14, 28),
            readerPageTheme = prefs[KEY_PAGE_THEME].toEnum(ReaderPageTheme.PAPER),
            readerPageMode = prefs[KEY_PAGE_MODE].toEnum(ReaderPageMode.SIMULATION),
            vocabularyLevel = prefs[KEY_VOCAB_LEVEL].toEnum(VocabularyLevel.CET4),
            ttsRate = (prefs[KEY_TTS_RATE] ?: 1.0f).coerceIn(0.5f, 2.0f),
        )
    }

    /** 写入主题模式。 */
    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[KEY_THEME] = mode.name }
    }

    /** 写入阅读字号（钳制到 14-28）。 */
    suspend fun setReaderFontSize(size: Int) {
        store.edit { it[KEY_FONT_SIZE] = size.coerceIn(14, 28) }
    }

    /** 写入阅读页背景。 */
    suspend fun setReaderPageTheme(theme: ReaderPageTheme) {
        store.edit { it[KEY_PAGE_THEME] = theme.name }
    }

    /** 写入翻页方式。 */
    suspend fun setReaderPageMode(mode: ReaderPageMode) {
        store.edit { it[KEY_PAGE_MODE] = mode.name }
    }

    /** 写入词汇等级。 */
    suspend fun setVocabularyLevel(level: VocabularyLevel) {
        store.edit { it[KEY_VOCAB_LEVEL] = level.name }
    }

    /** 写入 TTS 语速（钳制到 0.5-2.0）。 */
    suspend fun setTtsRate(rate: Float) {
        store.edit { it[KEY_TTS_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    /** 字符串 → 枚举容错还原（非法/空值回退 [fallback]）。 */
    private inline fun <reified T : Enum<T>> String?.toEnum(fallback: T): T =
        this?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback

    private companion object {
        /** 各设置项的偏好键。 */
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_FONT_SIZE = intPreferencesKey("reader_font_size")
        val KEY_PAGE_THEME = stringPreferencesKey("reader_page_theme")
        val KEY_PAGE_MODE = stringPreferencesKey("reader_page_mode")
        val KEY_VOCAB_LEVEL = stringPreferencesKey("vocabulary_level")
        val KEY_TTS_RATE = floatPreferencesKey("tts_rate")
    }
}
