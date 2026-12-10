package com.hfcypm.reader.feature.bookshelf

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookFormats
import com.hfcypm.reader.core.model.DifficultyLevel
import com.hfcypm.reader.feature.bookshelf.databinding.FragmentBookshelfBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BookshelfFragment : Fragment() {
    private val viewModel: BookshelfViewModel by viewModels()
    private var onOpenBook: ((String) -> Unit)? = null

    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentBookshelfBinding.inflate(inflater, container, false).root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentBookshelfBinding.bind(view)
        val adapter = BookAdapter(
            onOpen = { book -> onOpenBook?.invoke(book.id) },
            onRemove = { book -> viewModel.remove(book) },
        )
        binding.bookshelfList.layoutManager = LinearLayoutManager(requireContext())
        binding.bookshelfList.adapter = adapter
        val importAction = View.OnClickListener {
            openDocument.launch(BookFormats.pickerMimeTypes)
        }
        binding.bookshelfImport.setOnClickListener(importAction)
        binding.bookshelfEmptyImport.setOnClickListener(importAction)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.books.collect { books ->
                        adapter.submit(books)
                        binding.bookshelfEmpty.isVisible = books.isEmpty()
                    }
                }
                launch {
                    viewModel.uiState.collect { state ->
                        binding.bookshelfImportProgress.isVisible = state.importRunning
                        binding.bookshelfImportBar.progress = state.importPercent
                        binding.bookshelfImportText.text = state.importMessage
                        binding.bookshelfEmptyMessage.text =
                            state.seedMessage ?: getString(R.string.bookshelf_empty)
                    }
                }
            }
        }
    }

    fun setOnOpenBookListener(listener: (String) -> Unit) {
        onOpenBook = listener
    }

    private class BookAdapter(
        val onOpen: (Book) -> Unit,
        val onRemove: (Book) -> Unit,
    ) : RecyclerView.Adapter<BookAdapter.Holder>() {
        private val items = mutableListOf<Book>()

        fun submit(books: List<Book>) {
            items.clear()
            items.addAll(books)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
            return Holder(view)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            private val cover: View = view.findViewById(R.id.bookCover)
            private val title: TextView = view.findViewById(R.id.bookTitle)
            private val author: TextView = view.findViewById(R.id.bookAuthor)
            private val difficulty: TextView = view.findViewById(R.id.bookDifficulty)
            private val progress: TextView = view.findViewById(R.id.bookProgress)
            private val remove: ImageButton = view.findViewById(R.id.bookRemove)

            fun bind(book: Book) {
                cover.setBackgroundColor(book.coverColor.toColorInt())
                title.text = book.title
                author.text = book.author
                difficulty.text = itemView.context.getString(
                    R.string.bookshelf_difficulty_fmt,
                    difficultyLabel(book.difficultyLevel),
                )
                progress.text = itemView.context.getString(R.string.bookshelf_progress_fmt, book.progress)
                itemView.setOnClickListener { onOpen(book) }
                remove.setOnClickListener { onRemove(book) }
            }

            private fun difficultyLabel(level: DifficultyLevel): String = when (level) {
                DifficultyLevel.ELEMENTARY -> "入门"
                DifficultyLevel.INTERMEDIATE -> "中级"
                DifficultyLevel.UPPER_INTERMEDIATE -> "中高级"
                DifficultyLevel.ADVANCED -> "高级"
            }
        }
    }
}
