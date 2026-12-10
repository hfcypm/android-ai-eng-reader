/**
 * MineViewModel.kt — 设置页 ViewModel（feature:mine）
 *
 * 职责：暴露设置状态流并处理主题、词汇等级、TTS 语速、字号的修改。
 * [settings] 的初始值为 null：占位 AppSettings 默认值绝不能先到达 UI，
 * 否则 RadioGroup 反馈回路会把它写回覆盖用户偏好（历史 bug）。
 */
package com.hfcypm.reader.feature.mine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 设置页 ViewModel。 */
@HiltViewModel
class MineViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    /**
     * 首次真实推送前为 null——占位 [AppSettings] 默认值绝不能到达 UI，
     * 否则 RadioGroup 反馈回路会把它写回、覆盖用户偏好。
     */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 设置主题模式。 */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    /** 设置词汇等级。 */
    fun setVocabularyLevel(level: VocabularyLevel) {
        viewModelScope.launch { settingsRepository.setVocabularyLevel(level) }
    }

    /** 设置 TTS 语速。 */
    fun setTtsRate(rate: Float) {
        viewModelScope.launch { settingsRepository.setTtsRate(rate) }
    }

    /** 设置阅读字号。 */
    fun setFontSize(size: Int) {
        viewModelScope.launch { settingsRepository.setReaderFontSize(size) }
    }
}
