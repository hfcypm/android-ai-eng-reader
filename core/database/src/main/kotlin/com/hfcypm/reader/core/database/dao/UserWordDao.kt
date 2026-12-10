/**
 * UserWordDao.kt — 生词本数据访问对象（core:database）
 *
 * 职责：user_words 表的增删改查与 Flow 观察查询；SM-2 复习状态
 * 的更新也在此完成（复习次数、易度系数、间隔天数、到期时间）。
 */
package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.UserWordEntity
import kotlinx.coroutines.flow.Flow

/** 生词本 DAO。 */
@Dao
interface UserWordDao {

    /** 观察全部生词（按收录时间倒序）。 */
    @Query("SELECT * FROM user_words ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<UserWordEntity>>

    /** 按单词查询生词条目（不存在返回 null）。 */
    @Query("SELECT * FROM user_words WHERE word = :word")
    suspend fun get(word: String): UserWordEntity?

    /** 插入或更新生词（按主键 word 幂等）。 */
    @Upsert
    suspend fun upsert(row: UserWordEntity)

    /** 按单词删除生词。 */
    @Query("DELETE FROM user_words WHERE word = :word")
    suspend fun delete(word: String)

    /** 更新 SM-2 复习状态字段。 */
    @Query(
        "UPDATE user_words SET repetitions = :repetitions, easeFactor = :easeFactor, " +
            "intervalDays = :intervalDays, dueAt = :dueAt WHERE word = :word",
    )
    suspend fun updateReview(word: String, repetitions: Int, easeFactor: Double, intervalDays: Int, dueAt: Long)

    /** 统计生词总数。 */
    @Query("SELECT COUNT(*) FROM user_words")
    suspend fun count(): Int
}
