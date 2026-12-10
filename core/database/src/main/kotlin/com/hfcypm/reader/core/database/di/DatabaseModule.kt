/**
 * DatabaseModule.kt — 数据库依赖注入模块（core:database）
 *
 * 职责：以 Hilt 提供 [ReaderDatabase] 单例（基于文件的 reader.db）
 * 及各 DAO。@Singleton 保证整个进程只有一个数据库连接，
 * 所有 DAO 共享同一 InvalidationTracker（Flow 查询能感知写入）。
 */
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

/** 数据库 Hilt 模块：单例数据库 + 各 DAO 提供器。 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /** 提供基于文件的 Room 数据库单例（reader.db，随应用卸载清除）。 */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReaderDatabase =
        Room.databaseBuilder(context, ReaderDatabase::class.java, "reader.db")
            .build()

    /** 应用元数据 DAO。 */
    @Provides
    fun provideAppMetadataDao(database: ReaderDatabase): AppMetadataDao = database.appMetadataDao()

    /** 书架书籍 DAO。 */
    @Provides
    fun provideBookDao(database: ReaderDatabase): BookDao = database.bookDao()

    /** 生词本 DAO。 */
    @Provides
    fun provideUserWordDao(database: ReaderDatabase): UserWordDao = database.userWordDao()
}
