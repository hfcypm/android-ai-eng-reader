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
 * User data: shelf books and the word book. The offline dictionary lives in a
 * separate read-only asset database (see `DictionaryDataSource`).
 */
@Database(
    entities = [AppMetadataEntity::class, BookEntity::class, UserWordEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ReaderDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
    abstract fun bookDao(): BookDao
    abstract fun userWordDao(): UserWordDao
}
