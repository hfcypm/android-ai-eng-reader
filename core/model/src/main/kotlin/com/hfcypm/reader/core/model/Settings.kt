package com.hfcypm.reader.core.model

enum class ReaderPageTheme { PAPER, GREEN, NIGHT }

enum class ReaderPageMode { SIMULATION, COVER, SLIDE, SCROLL, NONE }

/** Framework-level settings. Business settings extend this model or add their own. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val readerFontSize: Int = 18,
    val readerPageTheme: ReaderPageTheme = ReaderPageTheme.PAPER,
    val readerPageMode: ReaderPageMode = ReaderPageMode.SIMULATION,
    val vocabularyLevel: VocabularyLevel = VocabularyLevel.CET4,
    val ttsRate: Float = 1.0f,
)
