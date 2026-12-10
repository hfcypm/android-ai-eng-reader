package com.hfcypm.reader.core.database.di

import android.content.Context
import androidx.room.Room
import com.hfcypm.reader.core.database.ReaderDatabase
import com.hfcypm.reader.core.database.dao.AppMetadataDao
import com.hfcypm.reader.core.database.dao.BookDao
import com.hfcypm.reader.core.database.dao.UserWordDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReaderDatabase =
        Room.databaseBuilder(context, ReaderDatabase::class.java, "reader.db")
            .build()

    @Provides
    fun provideAppMetadataDao(database: ReaderDatabase): AppMetadataDao = database.appMetadataDao()

    @Provides
    fun provideBookDao(database: ReaderDatabase): BookDao = database.bookDao()

    @Provides
    fun provideUserWordDao(database: ReaderDatabase): UserWordDao = database.userWordDao()
}
