package com.hfcypm.reader.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.hfcypm.reader.core.database.dao.AppMetadataDao
import com.hfcypm.reader.core.database.entity.AppMetadataEntity

/**
 * Room scaffold for business persistence. Ships with a generic metadata table;
 * add business entities and DAOs here, bump [version] and register migrations
 * in the database provider.
 */
@Database(entities = [AppMetadataEntity::class], version = 1, exportSchema = true)
abstract class ReaderDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
}
