package com.hfcypm.reader.feature.home

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.hfcypm.reader.core.designsystem.R as DesignR
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.ui.ext.launchAndRepeatOnStarted
import dagger.hilt.android.AndroidEntryPoint

/** Placeholder root page. Replace its content with real business UI. */
@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home) {
    private val viewModel: HomeViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val subtitle = view.findViewById<TextView>(R.id.homeSubtitle)
        launchAndRepeatOnStarted {
            viewModel.uiState.collect { state ->
                subtitle.text = getString(R.string.home_theme_mode, labelOf(state.themeMode))
            }
        }
    }

    private fun labelOf(mode: ThemeMode): String = getString(
        when (mode) {
            ThemeMode.SYSTEM -> DesignR.string.theme_system
            ThemeMode.LIGHT -> DesignR.string.theme_light
            ThemeMode.DARK -> DesignR.string.theme_dark
        },
    )
}
