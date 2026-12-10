package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.UserWordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserWordDao {
    @Query("SELECT * FROM user_words ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<UserWordEntity>>

    @Query("SELECT * FROM user_words WHERE word = :word")
    suspend fun get(word: String): UserWordEntity?

    @Upsert
    suspend fun upsert(row: UserWordEntity)

    @Query("DELETE FROM user_words WHERE word = :word")
    suspend fun delete(word: String)

    @Query(
        "UPDATE user_words SET repetitions = :repetitions, easeFactor = :easeFactor, " +
            "intervalDays = :intervalDays, dueAt = :dueAt WHERE word = :word",
    )
    suspend fun updateReview(word: String, repetitions: Int, easeFactor: Double, intervalDays: Int, dueAt: Long)

    @Query("SELECT COUNT(*) FROM user_words")
    suspend fun count(): Int
}
