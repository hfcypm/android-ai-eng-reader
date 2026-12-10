/**
 * ChapterAdapter.kt — 章节列表适配器（feature:reader）
 *
 * 职责：阅读器目录弹窗的章节列表：显示序号、标题、字数，
 * 高亮当前阅读章节，点击跳转。基于 ListAdapter + DiffUtil 增量刷新。
 */
package com.hfcypm.reader.feature.reader

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hfcypm.reader.core.model.BookChapter
import java.util.Locale

/**
 * 章节列表适配器：[currentIndex] 为当前阅读章节索引，[onClick] 为跳转回调。
 */
class ChapterAdapter(
    /** 当前阅读章节索引（用于高亮）。 */
    private val currentIndex: Int,
    /** 章节点击回调。 */
    private val onClick: (BookChapter) -> Unit,
) : ListAdapter<BookChapter, ChapterAdapter.ChapterViewHolder>(Diff) {

    /** 章节条目 ViewHolder。 */
    class ChapterViewHolder(root: View) : RecyclerView.ViewHolder(root) {
        val number: TextView = root.findViewById(R.id.chapterNumber)
        val title: TextView = root.findViewById(R.id.chapterTitle)
        val wordCount: TextView = root.findViewById(R.id.chapterWordCount)
        val current: TextView = root.findViewById(R.id.chapterCurrent)
    }

    /** 创建条目视图。 */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ChapterViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_chapter, parent, false),
    )

    /** 绑定章节数据与当前章高亮。 */
    override fun onBindViewHolder(holder: ChapterViewHolder, position: Int) {
        val chapter = getItem(position)
        holder.number.text = String.format(Locale.US, "%02d", chapter.index + 1)
        holder.title.text = chapter.title
        holder.wordCount.text = holder.itemView.context.getString(
            com.hfcypm.reader.core.designsystem.R.string.book_words,
            formatPlainCount(BookTextUtilsCounter.count(chapter.content)),
        )
        val isCurrent = chapter.index == currentIndex
        holder.current.isVisible = isCurrent
        holder.itemView.isSelected = isCurrent
        holder.title.setTypeface(null, if (isCurrent) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        holder.itemView.setOnClickListener { onClick(chapter) }
    }

    /** DiffUtil 回调：按章节索引判定同一性。 */
    private object Diff : DiffUtil.ItemCallback<BookChapter>() {
        override fun areItemsTheSame(oldItem: BookChapter, newItem: BookChapter) = oldItem.index == newItem.index
        override fun areContentsTheSame(oldItem: BookChapter, newItem: BookChapter) = oldItem == newItem
    }
}

/** 章节字数计数（非空白字符）。 */
private object BookTextUtilsCounter {
    fun count(text: String): Int = text.count { !it.isWhitespace() }
}
