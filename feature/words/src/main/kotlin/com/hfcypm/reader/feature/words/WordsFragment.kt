/**
 * WordsFragment.kt — 生词本页视图（feature:words）
 *
 * 职责：生词列表（原句语境 + 到期状态）、SM-2 翻卡复习弹窗
 *（翻面/四档评分）、删除生词。复习弹窗用 AlertDialog 承载。
 */
package com.hfcypm.reader.feature.words

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.hfcypm.reader.core.model.ReviewGrade
import com.hfcypm.reader.core.model.UserWord
import com.hfcypm.reader.feature.words.databinding.FragmentWordsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 生词本页 Fragment。 */
@AndroidEntryPoint
class WordsFragment : Fragment() {

    /** 生词本 ViewModel。 */
    private val viewModel: WordsViewModel by viewModels()

    /** 复习弹窗（复用同一实例，避免重复创建）。 */
    private var reviewDialog: Dialog? = null

    /** 创建视图。 */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentWordsBinding.inflate(inflater, container, false).root

    /** 绑定列表、复习入口与状态收集。 */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentWordsBinding.bind(view)
        val adapter = WordAdapter(onRemove = { word -> viewModel.remove(word) })
        binding.wordsList.layoutManager = LinearLayoutManager(requireContext())
        binding.wordsList.adapter = adapter

        binding.wordsReviewStart.setOnClickListener {
            viewModel.startReview()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // 生词列表 + 空态
                launch {
                    viewModel.words.collect { words ->
                        adapter.submit(words)
                        binding.wordsEmpty.isVisible = words.isEmpty()
                    }
                }
                // 到期复习提示
                launch {
                    viewModel.dueCount.collect { due ->
                        binding.wordsDueHint.text = if (due > 0) {
                            getString(R.string.words_review_due_fmt, due)
                        } else {
                            getString(R.string.words_review_none)
                        }
                    }
                }
                // 复习会话状态 → 弹窗显隐
                launch {
                    viewModel.review.collect { state ->
                        if (state.active) showReview(state) else dismissReview()
                    }
                }
            }
        }
    }

    /** 展示/刷新复习弹窗（当前卡片 + 翻面状态 + 评分按钮）。 */
    private fun showReview(state: ReviewUiState) {
        val word = state.current
        if (state.finished || word == null) {
            dismissReview()
            return
        }
        val dialog = reviewDialog ?: run {
            val content = layoutInflater.inflate(R.layout.dialog_review, null, false)
            AlertDialog.Builder(requireContext())
                .setView(content)
                .setCancelable(true)
                .setOnDismissListener { viewModel.dismissReview() }
                .create()
                .also { reviewDialog = it }
        }
        val content = dialog.findViewById<View>(android.R.id.content) ?: return
        // 通过弹窗自身的视图树绑定（AlertDialog 自定义视图适用）。
        val root = (dialog as? AlertDialog)?.window?.decorView ?: content
        root.findViewById<TextView>(R.id.reviewProgress)?.text =
            "${state.index + 1} / ${state.queue.size}"
        root.findViewById<TextView>(R.id.reviewWord)?.text = word.word
        root.findViewById<TextView>(R.id.reviewSentence)?.text = word.sentence
        root.findViewById<TextView>(R.id.reviewRevealHint)?.isVisible = !state.revealed
        root.findViewById<View>(R.id.reviewAnswerBox)?.isVisible = state.revealed
        // 点单词或提示翻面
        root.findViewById<TextView>(R.id.reviewWord)?.setOnClickListener {
            if (!viewModel.review.value.revealed) viewModel.reveal()
        }
        root.findViewById<TextView>(R.id.reviewRevealHint)?.setOnClickListener { viewModel.reveal() }
        // 四档评分按钮
        val grade = { g: ReviewGrade ->
            View.OnClickListener { viewModel.gradeCurrent(g) }
        }
        root.findViewById<MaterialButton>(R.id.reviewAgain)?.setOnClickListener(grade(ReviewGrade.AGAIN))
        root.findViewById<MaterialButton>(R.id.reviewHard)?.setOnClickListener(grade(ReviewGrade.HARD))
        root.findViewById<MaterialButton>(R.id.reviewGood)?.setOnClickListener(grade(ReviewGrade.GOOD))
        root.findViewById<MaterialButton>(R.id.reviewEasy)?.setOnClickListener(grade(ReviewGrade.EASY))
        if (!dialog.isShowing) dialog.show()
    }

    /** 关闭并释放复习弹窗。 */
    private fun dismissReview() {
        reviewDialog?.setOnDismissListener(null)
        reviewDialog?.dismiss()
        reviewDialog = null
    }

    /** 视图销毁时确保弹窗关闭。 */
    override fun onDestroyView() {
        dismissReview()
        super.onDestroyView()
    }

    /** 生词列表适配器。 */
    private class WordAdapter(val onRemove: (String) -> Unit) : RecyclerView.Adapter<WordAdapter.Holder>() {

        /** 列表数据。 */
        private val items = mutableListOf<UserWord>()

        /** 到期日期展示格式。 */
        private val dateFormat = SimpleDateFormat("MM-dd", Locale.getDefault())

        /** 提交新列表（全量刷新）。 */
        fun submit(words: List<UserWord>) {
            items.clear()
            items.addAll(words)
            notifyDataSetChanged()
        }

        /** 创建条目视图。 */
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_word, parent, false))

        /** 条目数。 */
        override fun getItemCount(): Int = items.size

        /** 绑定条目。 */
        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

        /** 生词条目 Holder：单词/原句/到期状态/删除。 */
        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            private val word: TextView = view.findViewById(R.id.wordText)
            private val sentence: TextView = view.findViewById(R.id.wordSentence)
            private val due: TextView = view.findViewById(R.id.wordDue)
            private val remove: ImageButton = view.findViewById(R.id.wordRemove)

            /** 绑定生词数据。 */
            fun bind(item: UserWord) {
                word.text = item.word
                sentence.text = item.sentence
                val isDue = item.dueAt <= System.currentTimeMillis()
                due.text = if (isDue) {
                    itemView.context.getString(R.string.words_due_now)
                } else {
                    itemView.context.getString(R.string.words_due_later) + " " + dateFormat.format(Date(item.dueAt))
                }
                remove.setOnClickListener { onRemove(item.word) }
            }
        }
    }
}
