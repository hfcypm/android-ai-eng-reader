/**
 * AppMetadataDao.kt — 应用元数据访问对象（core:database）
 *
 * 职责：app_metadata 键值表的通用读写（观察/查询/写入/删除），
 * 用于存放应用级状态（如种子版本标记）。
 */
package com.hfcypm.reader.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.hfcypm.reader.core.database.entity.AppMetadataEntity
import kotlinx.coroutines.flow.Flow

/** 通用元数据 DAO：对元数据表做观察/查询/写入/删除。 */
@Dao
interface AppMetadataDao {

    /** 观察某个键的元数据行。 */
    @Query("SELECT * FROM app_metadata WHERE `key` = :key")
    fun observe(key: String): Flow<AppMetadataEntity?>

    /** 同步查询某个键的元数据行。 */
    @Query("SELECT * FROM app_metadata WHERE `key` = :key")
    suspend fun get(key: String): AppMetadataEntity?

    /** 插入或更新元数据行。 */
    @Upsert
    suspend fun upsert(row: AppMetadataEntity)

    /** 删除某个键的元数据行。 */
    @Query("DELETE FROM app_metadata WHERE `key` = :key")
    suspend fun delete(key: String)
}
