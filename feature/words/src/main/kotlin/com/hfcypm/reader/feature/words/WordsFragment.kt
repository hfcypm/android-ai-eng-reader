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

@AndroidEntryPoint
class WordsFragment : Fragment() {
    private val viewModel: WordsViewModel by viewModels()
    private var reviewDialog: Dialog? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentWordsBinding.inflate(inflater, container, false).root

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
                launch {
                    viewModel.words.collect { words ->
                        adapter.submit(words)
                        binding.wordsEmpty.isVisible = words.isEmpty()
                    }
                }
                launch {
                    viewModel.dueCount.collect { due ->
                        binding.wordsDueHint.text = if (due > 0) {
                            getString(R.string.words_review_due_fmt, due)
                        } else {
                            getString(R.string.words_review_none)
                        }
                    }
                }
                launch {
                    viewModel.review.collect { state ->
                        if (state.active) showReview(state) else dismissReview()
                    }
                }
            }
        }
    }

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
        // Bind via the dialog's own view tree (works for AlertDialog custom views).
        val root = (dialog as? AlertDialog)?.window?.decorView ?: content
        root.findViewById<TextView>(R.id.reviewProgress)?.text =
            "${state.index + 1} / ${state.queue.size}"
        root.findViewById<TextView>(R.id.reviewWord)?.text = word.word
        root.findViewById<TextView>(R.id.reviewSentence)?.text = word.sentence
        root.findViewById<TextView>(R.id.reviewRevealHint)?.isVisible = !state.revealed
        root.findViewById<View>(R.id.reviewAnswerBox)?.isVisible = state.revealed
        root.findViewById<TextView>(R.id.reviewWord)?.setOnClickListener {
            if (!viewModel.review.value.revealed) viewModel.reveal()
        }
        root.findViewById<TextView>(R.id.reviewRevealHint)?.setOnClickListener { viewModel.reveal() }
        val grade = { g: ReviewGrade ->
            View.OnClickListener { viewModel.gradeCurrent(g) }
        }
        root.findViewById<MaterialButton>(R.id.reviewAgain)?.setOnClickListener(grade(ReviewGrade.AGAIN))
        root.findViewById<MaterialButton>(R.id.reviewHard)?.setOnClickListener(grade(ReviewGrade.HARD))
        root.findViewById<MaterialButton>(R.id.reviewGood)?.setOnClickListener(grade(ReviewGrade.GOOD))
        root.findViewById<MaterialButton>(R.id.reviewEasy)?.setOnClickListener(grade(ReviewGrade.EASY))
        if (!dialog.isShowing) dialog.show()
    }

    private fun dismissReview() {
        reviewDialog?.setOnDismissListener(null)
        reviewDialog?.dismiss()
        reviewDialog = null
    }

    override fun onDestroyView() {
        dismissReview()
        super.onDestroyView()
    }

    private class WordAdapter(val onRemove: (String) -> Unit) : RecyclerView.Adapter<WordAdapter.Holder>() {
        private val items = mutableListOf<UserWord>()
        private val dateFormat = SimpleDateFormat("MM-dd", Locale.getDefault())

        fun submit(words: List<UserWord>) {
            items.clear()
            items.addAll(words)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_word, parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            private val word: TextView = view.findViewById(R.id.wordText)
            private val sentence: TextView = view.findViewById(R.id.wordSentence)
            private val due: TextView = view.findViewById(R.id.wordDue)
            private val remove: ImageButton = view.findViewById(R.id.wordRemove)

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
