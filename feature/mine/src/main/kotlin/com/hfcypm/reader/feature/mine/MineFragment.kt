package com.hfcypm.reader.feature.mine

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.hfcypm.reader.core.designsystem.R as DesignR
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.ui.ext.launchAndRepeatOnStarted
import dagger.hilt.android.AndroidEntryPoint

/**
 * Placeholder root page with a small settings demo: it reads and writes the framework
 * theme mode through the domain contract. Replace with real business UI.
 */
@AndroidEntryPoint
class MineFragment : Fragment(R.layout.fragment_mine) {
    private val viewModel: MineViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val current = view.findViewById<TextView>(R.id.mineThemeMode)
        view.findViewById<View>(R.id.mineThemeSystem).setOnClickListener {
            viewModel.setThemeMode(ThemeMode.SYSTEM)
        }
        view.findViewById<View>(R.id.mineThemeLight).setOnClickListener {
            viewModel.setThemeMode(ThemeMode.LIGHT)
        }
        view.findViewById<View>(R.id.mineThemeDark).setOnClickListener {
            viewModel.setThemeMode(ThemeMode.DARK)
        }
        launchAndRepeatOnStarted {
            viewModel.uiState.collect { state ->
                current.text = getString(R.string.mine_theme_mode, labelOf(state.themeMode))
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
