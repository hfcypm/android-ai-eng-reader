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

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_preferences")

/** Preferences-backed settings. Business preferences extend this source or add their own. */
@Singleton
class ReaderPreferencesDataSource @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.readerDataStore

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

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setReaderFontSize(size: Int) {
        store.edit { it[KEY_FONT_SIZE] = size.coerceIn(14, 28) }
    }

    suspend fun setReaderPageTheme(theme: ReaderPageTheme) {
        store.edit { it[KEY_PAGE_THEME] = theme.name }
    }

    suspend fun setReaderPageMode(mode: ReaderPageMode) {
        store.edit { it[KEY_PAGE_MODE] = mode.name }
    }

    suspend fun setVocabularyLevel(level: VocabularyLevel) {
        store.edit { it[KEY_VOCAB_LEVEL] = level.name }
    }

    suspend fun setTtsRate(rate: Float) {
        store.edit { it[KEY_TTS_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(fallback: T): T =
        this?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_FONT_SIZE = intPreferencesKey("reader_font_size")
        val KEY_PAGE_THEME = stringPreferencesKey("reader_page_theme")
        val KEY_PAGE_MODE = stringPreferencesKey("reader_page_mode")
        val KEY_VOCAB_LEVEL = stringPreferencesKey("vocabulary_level")
        val KEY_TTS_RATE = floatPreferencesKey("tts_rate")
    }
}
