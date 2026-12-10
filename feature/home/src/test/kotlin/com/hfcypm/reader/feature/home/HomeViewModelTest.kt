package com.hfcypm.reader.feature.home

import com.hfcypm.reader.core.model.AppSettings
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.testing.FakeSettingsRepository
import com.hfcypm.reader.core.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `ui state follows the theme mode in settings`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeSettingsRepository(AppSettings(themeMode = ThemeMode.DARK))
        val viewModel = HomeViewModel(repository)

        val collectJob = launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        collectJob.cancel()
    }
}
