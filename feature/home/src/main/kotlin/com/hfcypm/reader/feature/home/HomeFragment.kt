/**
 * HomeFragment.kt — 发现页视图（feature:home）
 *
 * 职责：发现页信息流——内置预置书推荐（点击直达阅读器）+
 * Gutendex 搜索结果（一键下载入架），含搜索框、下载进度条与空态。
 * 列表用双 ViewType：分区标题行 + 书籍行。
 */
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

/** 发现页 Fragment。 */
@AndroidEntryPoint
class HomeFragment : Fragment() {

    /** 发现页 ViewModel。 */
    private val viewModel: HomeViewModel by viewModels()

    /** 打开书籍回调（预置书点击直达阅读器）。 */
    private var onOpenBook: ((String) -> Unit)? = null

    /** 创建视图。 */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentHomeBinding.inflate(inflater, container, false).root

    /** 绑定信息流列表、搜索与下载进度。 */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHomeBinding.bind(view)
        val adapter = DiscoveryAdapter(
            onOpenPreset = { book -> onOpenBook?.invoke(book.id) },
            onDownload = { catalog -> viewModel.download(catalog) },
        )
        binding.homeList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeList.adapter = adapter

        // 搜索：按钮点击 / 键盘搜索键 均触发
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
                // 信息流行 + 空态
                launch {
                    viewModel.rows.collect { rows ->
                        adapter.submit(rows)
                        binding.homeEmptyHint.isVisible = rows.isEmpty()
                    }
                }
                // 下载进度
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

    /** 触发搜索并收起键盘焦点。 */
    private fun runSearch(input: EditText) {
        viewModel.setQuery(input.text.toString())
        viewModel.search()
        input.clearFocus()
    }

    /** 注册打开书籍监听。 */
    fun setOnOpenBookListener(listener: (String) -> Unit) {
        onOpenBook = listener
    }

    /** 发现页信息流适配器：分区标题 + 预置书/目录书两种卡片。 */
    private class DiscoveryAdapter(
        val onOpenPreset: (Book) -> Unit,
        val onDownload: (CatalogBook) -> Unit,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        /** 列表数据。 */
        private val items = mutableListOf<DiscoveryRow>()

        /** 提交新列表（全量刷新）。 */
        fun submit(rows: List<DiscoveryRow>) {
            items.clear()
            items.addAll(rows)
            notifyDataSetChanged()
        }

        /** 行类型：标题 / 书籍。 */
        override fun getItemViewType(position: Int): Int =
            if (items[position] is DiscoveryRow.Header) TYPE_HEADER else TYPE_BOOK

        /** 创建行视图。 */
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == TYPE_HEADER) {
                HeaderHolder(inflater.inflate(R.layout.item_discover_header, parent, false))
            } else {
                BookHolder(inflater.inflate(R.layout.item_discover_book, parent, false))
            }
        }

        /** 行数。 */
        override fun getItemCount(): Int = items.size

        /** 绑定行。 */
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = items[position]) {
                is DiscoveryRow.Header -> (holder as HeaderHolder).bind(row)
                is DiscoveryRow.Preset -> (holder as BookHolder).bindPreset(row.book)
                is DiscoveryRow.Remote -> (holder as BookHolder).bindRemote(row.book)
            }
        }

        /** 分区标题 Holder。 */
        class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val title: TextView = view.findViewById(R.id.headerTitle)

            /** 绑定标题文案。 */
            fun bind(row: DiscoveryRow.Header) {
                title.text = row.title
            }
        }

        /** 书籍卡片 Holder（预置书"开始阅读" / 目录书"下载"）。 */
        inner class BookHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val title: TextView = view.findViewById(R.id.discoverTitle)
            private val author: TextView = view.findViewById(R.id.discoverAuthor)
            private val meta: TextView = view.findViewById(R.id.discoverMeta)
            private val action: Button = view.findViewById(R.id.discoverAction)

            /** 绑定预置书（点击开始阅读）。 */
            fun bindPreset(book: Book) {
                title.text = book.title
                author.text = book.author
                meta.text = book.summary
                action.text = itemView.context.getString(R.string.home_action_read)
                action.setOnClickListener { onOpenPreset(book) }
                itemView.setOnClickListener { onOpenPreset(book) }
            }

            /** 绑定目录书（点击下载入架）。 */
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
            /** 行类型常量。 */
            const val TYPE_HEADER = 0
            const val TYPE_BOOK = 1
        }
    }
}
