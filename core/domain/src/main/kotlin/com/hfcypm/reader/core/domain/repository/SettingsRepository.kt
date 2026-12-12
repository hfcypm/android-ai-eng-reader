/**
 * SettingsRepository.kt — 设置仓储契约（core:domain）
 *
 * 职责：定义主题、字号、阅读页皮肤、翻页方式、词汇等级、TTS 语速
 * 等设置的读写接口。实现位于 core:data（DataStore 持久化）。
 * 功能模块只依赖本契约，不接触 DataStore 类型。
 */
package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ReaderPageMode
import com.hfcypm.reader.core.model.ReaderPageTheme
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import kotlinx.coroutines.flow.Flow

/**
 * 设置仓储：功能模块只依赖这些契约；实现放在 :core:data。
 * 永远不要把 Room、DataStore 或网络类型暴露到上层。
 */
interface SettingsRepository {

    /** 设置变更流（每次修改都会推送最新配置）。 */
    val settings: Flow<AppSettings>

    /** 设置浅色/深色/跟随系统模式。 */
    suspend fun setThemeMode(mode: ThemeMode)

    /** 设置阅读字号（14-28）。 */
    suspend fun setReaderFontSize(size: Int)

    /** 设置阅读页背景（牛皮纸/眼绿/夜间）。 */
    suspend fun setReaderPageTheme(theme: ReaderPageTheme)

    /** 设置翻页方式（仿真/覆盖/滑动/平铺/无）。 */
    suspend fun setReaderPageMode(mode: ReaderPageMode)

    /** 设置用户自报词汇等级（驱动生词透视）。 */
    suspend fun setVocabularyLevel(level: VocabularyLevel)

    /** 设置 TTS 语速（0.75x-1.5x）。 */
    suspend fun setTtsRate(rate: Float)
}
