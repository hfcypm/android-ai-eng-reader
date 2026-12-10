package com.hfcypm.reader.feature.reader

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/**
 * Half-height lookup card: phonetic, exam tags, Chinese gloss for a tapped word,
 * plus TTS and one-tap add-to-notebook. Everything renders from local dictionary
 * data — no network on the hot path.
 */
class WordLookupSheet(
    private val context: Context,
    private val callbacks: Callbacks,
) {
    interface Callbacks {
        fun onSpeakWord()
        fun onSpeakSentence()
        fun onTranslateSentence()
        fun onAddToBook()
    }

    private var dialog: BottomSheetDialog? = null

    fun show(state: WordLookupUiState) {
        val sheet = dialog ?: BottomSheetDialog(context).also { d ->
            d.setContentView(LayoutInflater.from(context).inflate(R.layout.sheet_word_lookup, null, false))
            d.findViewById<MaterialButton>(R.id.lookupSpeakWordButton)?.setOnClickListener { callbacks.onSpeakWord() }
            d.findViewById<MaterialButton>(R.id.lookupSpeakSentence)?.setOnClickListener { callbacks.onSpeakSentence() }
            d.findViewById<MaterialButton>(R.id.lookupTranslate)?.setOnClickListener { callbacks.onTranslateSentence() }
            d.findViewById<MaterialButton>(R.id.lookupAddWord)?.setOnClickListener { callbacks.onAddToBook() }
            dialog = d
        }
        bind(sheet, state)
        if (!sheet.isShowing) sheet.show()
    }

    private fun bind(sheet: BottomSheetDialog, state: WordLookupUiState) {
        sheet.findViewById<TextView>(R.id.lookupWord)?.text = state.word
        sheet.findViewById<TextView>(R.id.lookupPhonetic)?.text = state.entry?.phonetic.orEmpty()
        sheet.findViewById<TextView>(R.id.lookupTags)?.visibility = View.GONE
        sheet.findViewById<TextView>(R.id.lookupTranslation)?.text = state.entry?.translation
            ?: if (state.word.isBlank()) "" else context.getString(R.string.lookup_not_found)
        sheet.findViewById<TextView>(R.id.lookupDefinition)?.apply {
            val def = state.entry?.definition.orEmpty()
            visibility = if (def.isBlank()) View.GONE else View.VISIBLE
            text = def
        }
        sheet.findViewById<TextView>(R.id.lookupSentence)?.apply {
            visibility = if (state.sentence.isBlank()) View.GONE else View.VISIBLE
            text = state.sentence
        }
        sheet.findViewById<TextView>(R.id.lookupSentenceTranslation)?.apply {
            val tr = state.sentenceTranslation.orEmpty()
            visibility = if (tr.isBlank()) View.GONE else View.VISIBLE
            text = tr
        }
        sheet.findViewById<MaterialButton>(R.id.lookupAddWord)?.apply {
            isEnabled = !state.saved
            text = if (state.saved) {
                context.getString(R.string.lookup_added)
            } else {
                context.getString(R.string.lookup_add_word)
            }
        }
    }

    fun dismiss() {
        dialog?.dismiss()
    }
}
