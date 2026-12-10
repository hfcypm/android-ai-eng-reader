package com.hfcypm.reader.core.data.repository

import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.database.entity.UserWordEntity
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookSource
import com.hfcypm.reader.core.model.DifficultyLevel
import com.hfcypm.reader.core.model.UserWord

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
    source = runCatching { BookSource.valueOf(source) }.getOrDefault(BookSource.LOCAL),
    difficultyScore = difficultyScore,
    difficultyLevel = runCatching { DifficultyLevel.valueOf(difficultyLevel) }.getOrDefault(DifficultyLevel.INTERMEDIATE),
)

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
