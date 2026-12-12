/**
 * ReaderDatabase.kt — Room 数据库定义（core:database）
 *
 * 职责：用户数据的本地数据库（reader.db）：书架书籍 [BookEntity]、
 * 生词本 [UserWordEntity] 与应用元数据 [AppMetadataEntity]。
 * 注意：离线词典存放在独立的只读资产数据库（见 DictionaryDataSource）。
 */
package com.hfcypm.reader.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.hfcypm.reader.core.database.dao.AppMetadataDao
import com.hfcypm.reader.core.database.dao.BookDao
import com.hfcypm.reader.core.database.dao.UserWordDao
import com.hfcypm.reader.core.database.entity.AppMetadataEntity
import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.database.entity.UserWordEntity

/**
 * 用户数据：书架书籍与生词本。离线词典放在独立的只读资产数据库
 *（见 `DictionaryDataSource`）。
 */
@Database(
    entities = [AppMetadataEntity::class, BookEntity::class, UserWordEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ReaderDatabase : RoomDatabase() {

    /** 应用元数据访问对象（种子版本标记等）。 */
    abstract fun appMetadataDao(): AppMetadataDao

    /** 书架书籍访问对象。 */
    abstract fun bookDao(): BookDao

    /** 生词本访问对象。 */
    abstract fun userWordDao(): UserWordDao
}
