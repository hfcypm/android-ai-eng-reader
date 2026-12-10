/**
 * BookshelfFragment.kt — 书架页视图（feature:bookshelf）
 *
 * 职责：书架书籍列表展示（封面色块/难度/进度）、SAF 文件导入入口
 * （进度条回传）、移除书籍，以及空态（含预置书安装诊断信息）。
 * 点击书籍通过 onOpenBook 回调直达阅读器（无详情页）。
 */
package com.hfcypm.reader.feature.bookshelf

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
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

/** 书架页 Fragment。 */
@AndroidEntryPoint
class BookshelfFragment : Fragment() {

    /** 书架 ViewModel。 */
    private val viewModel: BookshelfViewModel by viewModels()

    /** 打开书籍回调（由 MainActivity 转发到阅读器）。 */
    private var onOpenBook: ((String) -> Unit)? = null

    /** SAF 文档选择器：选择后触发导入。 */
    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }

    /** 创建视图（ViewBinding 膨胀）。 */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentBookshelfBinding.inflate(inflater, container, false).root

    /** 绑定列表、导入按钮与状态收集。 */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentBookshelfBinding.bind(view)
        val adapter = BookAdapter(
            onOpen = { book -> onOpenBook?.invoke(book.id) },
            onRemove = { book -> viewModel.remove(book) },
        )
        binding.bookshelfList.layoutManager = LinearLayoutManager(requireContext())
        binding.bookshelfList.adapter = adapter
        // 导入入口：顶栏按钮与空态按钮共用
        val importAction = View.OnClickListener {
            openDocument.launch(BookFormats.pickerMimeTypes)
        }
        binding.bookshelfImport.setOnClickListener(importAction)
        binding.bookshelfEmptyImport.setOnClickListener(importAction)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // 书籍列表 + 空态显隐
                launch {
                    viewModel.books.collect { books ->
                        adapter.submit(books)
                        binding.bookshelfEmpty.isVisible = books.isEmpty()
                    }
                }
                // 导入进度 + 空态诊断文案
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

    /** 注册打开书籍监听。 */
    fun setOnOpenBookListener(listener: (String) -> Unit) {
        onOpenBook = listener
    }

    /** 书籍卡片列表适配器。 */
    private class BookAdapter(
        val onOpen: (Book) -> Unit,
        val onRemove: (Book) -> Unit,
    ) : RecyclerView.Adapter<BookAdapter.Holder>() {

        /** 列表数据。 */
        private val items = mutableListOf<Book>()

        /** 提交新列表（全量刷新）。 */
        fun submit(books: List<Book>) {
            items.clear()
            items.addAll(books)
            notifyDataSetChanged()
        }

        /** 创建卡片视图。 */
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
            return Holder(view)
        }

        /** 条目数。 */
        override fun getItemCount(): Int = items.size

        /** 绑定卡片。 */
        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

        /** 书籍卡片 Holder：封面色块/书名/作者/难度/进度/删除。 */
        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            private val cover: View = view.findViewById(R.id.bookCover)
            private val title: TextView = view.findViewById(R.id.bookTitle)
            private val author: TextView = view.findViewById(R.id.bookAuthor)
            private val difficulty: TextView = view.findViewById(R.id.bookDifficulty)
            private val progress: TextView = view.findViewById(R.id.bookProgress)
            private val remove: ImageButton = view.findViewById(R.id.bookRemove)

            /** 绑定书籍数据与点击事件。 */
            fun bind(book: Book) {
                cover.setBackgroundColor(coverColorArgb(book.coverColor))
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

            /** 难度分级中文标签。 */
            private fun difficultyLabel(level: DifficultyLevel): String = when (level) {
                DifficultyLevel.ELEMENTARY -> "入门"
                DifficultyLevel.INTERMEDIATE -> "中级"
                DifficultyLevel.UPPER_INTERMEDIATE -> "中高级"
                DifficultyLevel.ADVANCED -> "高级"
            }
        }
    }
}

/**
 * 封面色值 Long → ARGB Int。
 *
 * coverColor 存的是普通 ARGB 十六进制（如 0xFF3F5968）的宽整数，
 * 直接取低 32 位即为 ARGB 色值。⚠️ 禁止改用 `Color.toArgb(long)` /
 * `Long.toColorInt()` 这类会把参数解释为"扩展色彩空间 long"的 API：
 * 普通 ARGB 值的高位会被误读成 ColorSpace ID 而崩溃
 *（IllegalArgumentException: Invalid ID, must be in the range [0..16)）。
 */
internal fun coverColorArgb(coverColor: Long): Int = coverColor.toInt()
