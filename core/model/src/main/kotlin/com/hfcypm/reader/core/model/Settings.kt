/**
 * Settings.kt — 应用设置模型（core:model）
 *
 * 职责：定义阅读器相关的全局设置项（主题、字号、翻页方式、
 * 词汇等级、TTS 语速），由 core:datastore 持久化到 DataStore。
 */
package com.hfcypm.reader.core.model

/** 阅读页背景皮肤：牛皮纸 / 眼绿 / 夜间。 */
enum class ReaderPageTheme { PAPER, GREEN, NIGHT }

/** 翻页模式：仿真卷页 / 覆盖 / 平滑滑动 / 平铺滚动 / 无动画。 */
enum class ReaderPageMode { SIMULATION, COVER, SLIDE, SCROLL, NONE }

/** 全局设置集合；业务扩展项在此模型上追加字段即可。 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,                 // 浅色/深色模式
    val readerFontSize: Int = 18,                                // 阅读字号（14-28）
    val readerPageTheme: ReaderPageTheme = ReaderPageTheme.PAPER, // 阅读页背景
    val readerPageMode: ReaderPageMode = ReaderPageMode.SIMULATION, // 翻页方式
    val vocabularyLevel: VocabularyLevel = VocabularyLevel.CET4,  // 用户自报词汇等级
    val ttsRate: Float = 1.0f,                                   // TTS 语速 0.75x-1.5x
)
