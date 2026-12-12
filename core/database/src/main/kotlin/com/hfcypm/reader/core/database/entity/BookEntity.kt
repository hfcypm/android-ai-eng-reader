/**
 * BookEntity.kt — 书架书籍表实体（core:database）
 *
 * 职责：books 表结构，存放书架书籍的元信息；章节正文不进库，
 * 存于文件式正文存储（BookContentStore），表中只留 localPath 指针。
 */
package com.hfcypm.reader.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 书架书籍元信息；章节正文存放在文件式正文存储中。 */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,   // 稳定 id（预置书为 preset_<文件名>，导入书为 UUID）
    val title: String,
    val author: String,
    val summary: String,
    val category: String,
    val coverColor: Long,         // 封面色块（无封面时的占位色）
    val progress: Int,            // 阅读进度百分比 0-100
    val totalMinutes: Int,        // 预估总阅读时长（分钟）
    val isFavorite: Boolean,
    val format: String,           // 原始文件格式（TXT/EPUB/…）
    val localPath: String,        // 正文 JSON 文件路径
    val isInBookshelf: Boolean,   // 是否在书架上（软删除标记）
    val chapterCount: Int,
    val wordCount: Int,
    val importedAt: Long,         // 导入时间戳（排序用）
    val lastReadChapter: Int,     // 上次阅读章节索引
    val shelfOrder: Int,          // 书架手动排序权重
    val source: String,           // 来源：PRESET/LOCAL/GUTENDEX
    val difficultyScore: Double,  // Flesch 可读性原始分值
    val difficultyLevel: String,  // 难度分级：入门/中级/中高级/高级
)
