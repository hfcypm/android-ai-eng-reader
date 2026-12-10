/**
 * BookMappers.kt — 实体与领域模型互转（core:data）
 *
 * 职责：BookEntity ↔ Book、UserWordEntity ↔ UserWord 的映射扩展函数。
 * 枚举字段从数据库字符串还原时做容错（runCatching + 默认值），
 * 防止历史数据里的非法枚举值导致读取崩溃。
 */
package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.database.entity.UserWordEntity
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookSource
import com.hfcypm.reader.core.model.DifficultyLevel
import com.hfcypm.reader.core.model.UserWord

/** 书籍实体 → 领域模型（枚举字段容错还原）。 */
internal fun BookEntity.toDomain(): Book = Book(
    id = id,
    title = title,
    author = author,
    summary = summary,
    category = category,
    coverColor = coverColor,
    progress = progress,
    totalMinutes = totalMinutes,
    isFavorite = isFavorite,
    format = format,
    localPath = localPath,
    isInBookshelf = isInBookshelf,
    chapterCount = chapterCount,
    wordCount = wordCount,
    importedAt = importedAt,
    lastReadChapter = lastReadChapter,
    shelfOrder = shelfOrder,
    // 非法来源值兜底为 LOCAL
    source = runCatching { BookSource.valueOf(source) }.getOrDefault(BookSource.LOCAL),
    difficultyScore = difficultyScore,
    // 非法难度值兜底为 INTERMEDIATE
    difficultyLevel = runCatching { DifficultyLevel.valueOf(difficultyLevel) }.getOrDefault(DifficultyLevel.INTERMEDIATE),
)

/** 领域模型 → 书籍实体（枚举字段存字符串名）。 */
internal fun Book.toEntity(): BookEntity = BookEntity(
    id = id,
    title = title,
    author = author,
    summary = summary,
    category = category,
    coverColor = coverColor,
    progress = progress,
    totalMinutes = totalMinutes,
    isFavorite = isFavorite,
    format = format,
    localPath = localPath,
    isInBookshelf = isInBookshelf,
    chapterCount = chapterCount,
    wordCount = wordCount,
    importedAt = importedAt,
    lastReadChapter = lastReadChapter,
    shelfOrder = shelfOrder,
    source = source.name,
    difficultyScore = difficultyScore,
    difficultyLevel = difficultyLevel.name,
)

/** 生词实体 → 领域模型。 */
internal fun UserWordEntity.toDomain(): UserWord = UserWord(
    word = word,
    sentence = sentence,
    bookTitle = bookTitle,
    addedAt = addedAt,
    repetitions = repetitions,
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    dueAt = dueAt,
)

/** 领域模型 → 生词实体。 */
internal fun UserWord.toEntity(): UserWordEntity = UserWordEntity(
    word = word,
    sentence = sentence,
    bookTitle = bookTitle,
    addedAt = addedAt,
    repetitions = repetitions,
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    dueAt = dueAt,
)
