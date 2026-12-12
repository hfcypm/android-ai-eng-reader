/**
 * BookDao.kt — 书架书籍数据访问对象（core:database）
 *
 * 职责：books 表的增删改查与 Flow 观察查询。书架列表查询带
 * `isInBookshelf = 1` 过滤（软删除），排序为 shelfOrder 升序 + 导入时间倒序。
 */
package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.BookEntity
import kotlinx.coroutines.flow.Flow

/** 书架书籍 DAO。 */
@Dao
interface BookDao {

    /** 观察书架上的书籍列表（按 shelfOrder 升序、导入时间倒序）。 */
    @Query("SELECT * FROM books WHERE isInBookshelf = 1 ORDER BY shelfOrder ASC, importedAt DESC")
    fun observeShelfBooks(): Flow<List<BookEntity>>

    /** 观察单本书（不过滤书架标记，自愈种子用它判断书是否存在）。 */
    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: String): Flow<BookEntity?>

    /** 按 id 同步查询单本书（不存在返回 null）。 */
    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBook(bookId: String): BookEntity?

    /** 插入或更新书籍（按主键 id 幂等）。 */
    @Upsert
    suspend fun upsert(book: BookEntity)

    /** 按 id 硬删除书籍记录。 */
    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun delete(bookId: String)

    /** 更新阅读进度与当前章节索引。 */
    @Query("UPDATE books SET progress = :progress, lastReadChapter = :chapterIndex WHERE id = :bookId")
    suspend fun updateProgress(bookId: String, progress: Int, chapterIndex: Int)

    /** 设置/取消收藏。 */
    @Query("UPDATE books SET isFavorite = :favorite WHERE id = :bookId")
    suspend fun setFavorite(bookId: String, favorite: Boolean)

    /** 设置书架排序权重。 */
    @Query("UPDATE books SET shelfOrder = :order WHERE id = :bookId")
    suspend fun setShelfOrder(bookId: String, order: Int)

    /** 统计 books 表总行数（含非书架行；用于生成排序权重）。 */
    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int
}
