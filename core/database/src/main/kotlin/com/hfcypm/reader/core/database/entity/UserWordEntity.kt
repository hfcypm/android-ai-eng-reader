/**
 * UserWordEntity.kt — 生词本表实体（core:database）
 *
 * 职责：user_words 表结构：单词 + 收录时的原句语境 + SM-2 复习状态。
 * 主键为单词本身（同一单词只收录一次）。
 */
package com.hfcypm.reader.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 生词本条目：原句语境 + SM-2 复习状态。 */
@Entity(tableName = "user_words")
data class UserWordEntity(
    @PrimaryKey val word: String, // 单词（小写规范化后）
    val sentence: String,         // 收录时的原句语境
    val bookTitle: String,        // 语境来源书名
    val addedAt: Long,            // 收录时间戳
    val repetitions: Int,         // SM-2 累计复习次数
    val easeFactor: Double,       // SM-2 易度系数
    val intervalDays: Int,        // 当前复习间隔（天）
    val dueAt: Long,              // 下次复习到期时间戳
)
