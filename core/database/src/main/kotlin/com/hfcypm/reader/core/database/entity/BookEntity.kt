package com.hfcypm.reader.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Shelf book metadata. Chapter bodies live in the file-backed content store. */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val summary: String,
    val category: String,
    val coverColor: Long,
    val progress: Int,
    val totalMinutes: Int,
    val isFavorite: Boolean,
    val format: String,
    val localPath: String,
    val isInBookshelf: Boolean,
    val chapterCount: Int,
    val wordCount: Int,
    val importedAt: Long,
    val lastReadChapter: Int,
    val shelfOrder: Int,
    val source: String,
    val difficultyScore: Double,
    val difficultyLevel: String,
)
