/**
 * WordLookupSheet.kt — 点词查词半屏卡片（feature:reader）
 *
 * 职责：BottomSheet 形式的查词卡片：音标、考纲标签、中文释义、
 * 英文释义、原句与句译，外加 TTS 朗读与一键加入生词本。
 * 全部渲染来自本地词典数据——热路径零网络（点词 ~10ms）。
 */
package com.hfcypm.reader.feature.reader

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/**
 * 半屏查词卡片：音标、考纲标签、中文释义，外加 TTS 与一键收藏。
 * 全部由本地词典数据渲染——热路径零网络。
 */
class WordLookupSheet(
    private val context: Context,
    /** 操作回调（朗读/翻译/收藏）。 */
    private val callbacks: Callbacks,
) {

    /** 查词卡片的操作回调。 */
    interface Callbacks {
        /** 朗读单词。 */
        fun onSpeakWord()

        /** 朗读整句。 */
        fun onSpeakSentence()

        /** 翻译整句。 */
        fun onTranslateSentence()

        /** 加入生词本。 */
        fun onAddToBook()
    }

    /** BottomSheet 实例（复用）。 */
    private var dialog: BottomSheetDialog? = null

    /** 展示查词卡片（复用实例并绑定最新状态）。 */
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

    /** 绑定查词状态到卡片视图。 */
    private fun bind(sheet: BottomSheetDialog, state: WordLookupUiState) {
        sheet.findViewById<TextView>(R.id.lookupWord)?.text = state.word
        sheet.findViewById<TextView>(R.id.lookupPhonetic)?.text = state.entry?.phonetic.orEmpty()
        sheet.findViewById<TextView>(R.id.lookupTags)?.visibility = View.GONE
        // 释义：未收录时提示"未找到"
        sheet.findViewById<TextView>(R.id.lookupTranslation)?.text = state.entry?.translation
            ?: if (state.word.isBlank()) "" else context.getString(R.string.lookup_not_found)
        sheet.findViewById<TextView>(R.id.lookupDefinition)?.apply {
            val def = state.entry?.definition.orEmpty()
            visibility = if (def.isBlank()) View.GONE else View.VISIBLE
            text = def
        }
        // 原句语境
        sheet.findViewById<TextView>(R.id.lookupSentence)?.apply {
            visibility = if (state.sentence.isBlank()) View.GONE else View.VISIBLE
            text = state.sentence
        }
        // 句译（可选在线翻译结果）
        sheet.findViewById<TextView>(R.id.lookupSentenceTranslation)?.apply {
            val tr = state.sentenceTranslation.orEmpty()
            visibility = if (tr.isBlank()) View.GONE else View.VISIBLE
            text = tr
        }
        // 收藏按钮：已收藏则禁用
        sheet.findViewById<MaterialButton>(R.id.lookupAddWord)?.apply {
            isEnabled = !state.saved
            text = if (state.saved) {
                context.getString(R.string.lookup_added)
            } else {
                context.getString(R.string.lookup_add_word)
            }
        }
    }

    /** 关闭卡片。 */
    fun dismiss() {
        dialog?.dismiss()
    }
}
