package com.hfcypm.reader.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Word book entry with the sentence the learner met the word in, plus SM-2 state. */
@Entity(tableName = "user_words")
data class UserWordEntity(
    @PrimaryKey val word: String,
    val sentence: String,
    val bookTitle: String,
    val addedAt: Long,
    val repetitions: Int,
    val easeFactor: Double,
    val intervalDays: Int,
    val dueAt: Long,
)
