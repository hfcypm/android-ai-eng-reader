/**
 * AppMetadataEntity.kt — 应用元数据表实体（core:database）
 *
 * 职责：app_metadata 通用键值表，存放应用级状态
 *（如预置书种子版本标记）。产品演进后可替换为具体业务实体。
 */
package com.hfcypm.reader.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 通用键值元数据行，用于应用级状态。 */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val key: String, // 状态键名
    val value: String,           // 状态值
)
