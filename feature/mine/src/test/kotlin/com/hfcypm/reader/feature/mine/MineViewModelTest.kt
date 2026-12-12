/**
 * MineViewModelTest.kt — 设置页 ViewModel 单元测试
 *
 * 设置写入与状态流行为。
 */
package com.hfcypm.reader.feature.mine

import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.testing.FakeSettingsRepository
import com.hfcypm.reader.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MineViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `setThemeMode writes through the repository`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = MineViewModel(repository)

        viewModel.setThemeMode(ThemeMode.DARK)
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, repository.settingsState.value.themeMode)
    }
}
