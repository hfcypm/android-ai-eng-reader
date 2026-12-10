package com.hfcypm.reader.feature.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.CatalogBook
import com.hfcypm.reader.feature.home.databinding.FragmentHomeBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by viewModels()
    private var onOpenBook: ((String) -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentHomeBinding.inflate(inflater, container, false).root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHomeBinding.bind(view)
        val adapter = DiscoveryAdapter(
            onOpenPreset = { book -> onOpenBook?.invoke(book.id) },
            onDownload = { catalog -> viewModel.download(catalog) },
        )
        binding.homeList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeList.adapter = adapter

        binding.homeSearchButton.setOnClickListener { runSearch(binding.homeSearchInput) }
        binding.homeSearchInput.setOnEditorActionListener { input, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch(input as EditText)
                true
            } else {
                false
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.rows.collect { rows ->
                        adapter.submit(rows)
                        binding.homeEmptyHint.isVisible = rows.isEmpty()
                    }
                }
                launch {
                    viewModel.uiState.collect { state ->
                        binding.homeImportProgress.isVisible = state.downloadRunning
                        binding.homeImportBar.progress = state.downloadPercent
                        binding.homeImportText.text = state.downloadMessage
                    }
                }
            }
        }
    }

    private fun runSearch(input: EditText) {
        viewModel.setQuery(input.text.toString())
        viewModel.search()
        input.clearFocus()
    }

    fun setOnOpenBookListener(listener: (String) -> Unit) {
        onOpenBook = listener
    }

    private class DiscoveryAdapter(
        val onOpenPreset: (Book) -> Unit,
        val onDownload: (CatalogBook) -> Unit,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val items = mutableListOf<DiscoveryRow>()

        fun submit(rows: List<DiscoveryRow>) {
            items.clear()
            items.addAll(rows)
            notifyDataSetChanged()
        }

        override fun getItemViewType(position: Int): Int =
            if (items[position] is DiscoveryRow.Header) TYPE_HEADER else TYPE_BOOK

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == TYPE_HEADER) {
                HeaderHolder(inflater.inflate(R.layout.item_discover_header, parent, false))
            } else {
                BookHolder(inflater.inflate(R.layout.item_discover_book, parent, false))
            }
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = items[position]) {
                is DiscoveryRow.Header -> (holder as HeaderHolder).bind(row)
                is DiscoveryRow.Preset -> (holder as BookHolder).bindPreset(row.book)
                is DiscoveryRow.Remote -> (holder as BookHolder).bindRemote(row.book)
            }
        }

        class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val title: TextView = view.findViewById(R.id.headerTitle)
            fun bind(row: DiscoveryRow.Header) {
                title.text = row.title
            }
        }

        inner class BookHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val title: TextView = view.findViewById(R.id.discoverTitle)
            private val author: TextView = view.findViewById(R.id.discoverAuthor)
            private val meta: TextView = view.findViewById(R.id.discoverMeta)
            private val action: Button = view.findViewById(R.id.discoverAction)

            fun bindPreset(book: Book) {
                title.text = book.title
                author.text = book.author
                meta.text = book.summary
                action.text = itemView.context.getString(R.string.home_action_read)
                action.setOnClickListener { onOpenPreset(book) }
                itemView.setOnClickListener { onOpenPreset(book) }
            }

            fun bindRemote(book: CatalogBook) {
                title.text = book.title
                author.text = book.author
                meta.text = itemView.context.getString(R.string.home_downloads_fmt, book.downloadCount)
                action.text = itemView.context.getString(R.string.home_action_download)
                action.setOnClickListener { onDownload(book) }
                itemView.setOnClickListener { onDownload(book) }
            }
        }

        private companion object {
            const val TYPE_HEADER = 0
            const val TYPE_BOOK = 1
        }
    }
}
