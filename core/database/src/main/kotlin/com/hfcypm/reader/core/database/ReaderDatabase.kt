package com.hfcypm.reader.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room scaffold for business persistence. Add entities and DAOs here as the product grows,
 * bump [version] and register migrations in the database provider below.
 */
@Database(entities = [], version = 1, exportSchema = true)
abstract class ReaderDatabase : RoomDatabase()
