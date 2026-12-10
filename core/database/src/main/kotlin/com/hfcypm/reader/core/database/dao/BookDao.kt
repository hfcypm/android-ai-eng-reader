package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books WHERE isInBookshelf = 1 ORDER BY shelfOrder ASC, importedAt DESC")
    fun observeShelfBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: String): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBook(bookId: String): BookEntity?

    @Upsert
    suspend fun upsert(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun delete(bookId: String)

    @Query("UPDATE books SET progress = :progress, lastReadChapter = :chapterIndex WHERE id = :bookId")
    suspend fun updateProgress(bookId: String, progress: Int, chapterIndex: Int)

    @Query("UPDATE books SET isFavorite = :favorite WHERE id = :bookId")
    suspend fun setFavorite(bookId: String, favorite: Boolean)

    @Query("UPDATE books SET shelfOrder = :order WHERE id = :bookId")
    suspend fun setShelfOrder(bookId: String, order: Int)

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int
}
