package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.AppMetadataEntity
import kotlinx.coroutines.flow.Flow

/** DAO template: observe/get/upsert/delete against the metadata table. */
@Dao
interface AppMetadataDao {
    @Query("SELECT * FROM app_metadata WHERE `key` = :key")
    fun observe(key: String): Flow<AppMetadataEntity?>

    @Query("SELECT * FROM app_metadata WHERE `key` = :key")
    suspend fun get(key: String): AppMetadataEntity?

    @Upsert
    suspend fun upsert(row: AppMetadataEntity)

    @Query("DELETE FROM app_metadata WHERE `key` = :key")
    suspend fun delete(key: String)
}
