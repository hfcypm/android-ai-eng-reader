package com.hfcypm.reader.feature.mine

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.hfcypm.reader.core.model.ThemeMode
import com.hfcypm.reader.core.model.VocabularyLevel
import com.hfcypm.reader.feature.mine.databinding.FragmentMineBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@AndroidEntryPoint
class MineFragment : Fragment() {
    private val viewModel: MineViewModel by viewModels()

    /** Guards against programmatic view updates re-triggering their listeners into writes. */
    private var suppressUiCallbacks = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentMineBinding.inflate(inflater, container, false).root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentMineBinding.bind(view)

        binding.mineThemeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (suppressUiCallbacks) return@setOnCheckedChangeListener
            val mode = when (checkedId) {
                R.id.mineThemeLight -> ThemeMode.LIGHT
                R.id.mineThemeDark -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
            viewModel.setThemeMode(mode)
        }

        val levelLabels = listOf(
            "初中 (中考)" to VocabularyLevel.BEGINNER,
            "高中 (高考)" to VocabularyLevel.HIGH_SCHOOL,
            "大学四级" to VocabularyLevel.CET4,
            "大学六级" to VocabularyLevel.CET6,
            "雅思 / 托福" to VocabularyLevel.IELTS_TOEFL,
            "GRE" to VocabularyLevel.GRE,
        )
        binding.mineVocabSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            levelLabels.map { it.first },
        )
        binding.mineVocabSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                if (suppressUiCallbacks) return
                val target = levelLabels[position].second
                // Spinner callbacks can be posted; only a genuine change may write.
                if (viewModel.settings.value?.vocabularyLevel == target) return
                viewModel.setVocabularyLevel(target)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        binding.mineTtsRate.addOnChangeListener { _, value, fromUser ->
            binding.mineTtsRateValue.text = String.format("%.2fx", value)
            if (fromUser && !suppressUiCallbacks) viewModel.setTtsRate(value)
        }
        binding.mineFontSize.addOnChangeListener { _, value, fromUser ->
            binding.mineFontSizeValue.text = value.toInt().toString()
            if (fromUser && !suppressUiCallbacks) viewModel.setFontSize(value.toInt())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { settings ->
                    if (settings == null) return@collect
                    suppressUiCallbacks = true
                    try {
                        binding.mineThemeGroup.check(
                            when (settings.themeMode) {
                                ThemeMode.LIGHT -> R.id.mineThemeLight
                                ThemeMode.DARK -> R.id.mineThemeDark
                                ThemeMode.SYSTEM -> R.id.mineThemeSystem
                            },
                        )
                        val levelIndex = levelLabels.indexOfFirst { it.second == settings.vocabularyLevel }
                        if (levelIndex >= 0 && binding.mineVocabSpinner.selectedItemPosition != levelIndex) {
                            binding.mineVocabSpinner.setSelection(levelIndex)
                        }
                        binding.mineTtsRate.value = alignTtsRate(settings.ttsRate)
                        binding.mineTtsRateValue.text = String.format("%.2fx", settings.ttsRate)
                        binding.mineFontSize.value = settings.readerFontSize.toFloat().coerceIn(14f, 28f)
                        binding.mineFontSizeValue.text = settings.readerFontSize.toString()
                    } finally {
                        suppressUiCallbacks = false
                    }
                }
            }
        }
    }

    /** Slider requires values aligned to stepSize (0.25) starting at valueFrom (0.75). */
    private fun alignTtsRate(rate: Float): Float {
        val clamped = rate.coerceIn(0.75f, 1.5f)
        val steps = ((clamped - 0.75f) / 0.25f).roundToInt()
        return 0.75f + steps * 0.25f
    }
}
