/**
 * DataModule.kt — 数据层依赖注入模块（core:data）
 *
 * 职责：
 * 1. [DispatcherModule]：提供 IO / Default 协程调度器的注入绑定；
 * 2. [DataModule]：把各仓储实现类绑定到 core:domain 的契约接口。
 * 功能模块只依赖 domain 接口，实现细节由 Hilt 在此装配。
 */
package com.hfcypm.reader.core.data.di

import com.hfcypm.reader.core.common.dispatcher.DefaultDispatcher
import com.hfcypm.reader.core.common.dispatcher.IoDispatcher
import com.hfcypm.reader.core.data.repository.DefaultBookRepository
import com.hfcypm.reader.core.data.repository.DefaultCatalogRepository
import com.hfcypm.reader.core.data.repository.DefaultDictionaryRepository
import com.hfcypm.reader.core.data.repository.DefaultSettingsRepository
import com.hfcypm.reader.core.data.repository.DefaultTranslateRepository
import com.hfcypm.reader.core.data.repository.DefaultWordBookRepository
import com.hfcypm.reader.core.domain.repository.BookRepository
import com.hfcypm.reader.core.domain.repository.CatalogRepository
import com.hfcypm.reader.core.domain.repository.DictionaryRepository
import com.hfcypm.reader.core.domain.repository.SettingsRepository
import com.hfcypm.reader.core.domain.repository.TranslateRepository
import com.hfcypm.reader.core.domain.repository.WordBookRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/** 协程调度器绑定：IO（磁盘/网络）与 Default（CPU 计算）。 */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {

    /** IO 调度器（数据库、文件、网络）。 */
    @Provides @IoDispatcher fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    /** Default 调度器（解析、可读性分析等 CPU 密集任务）。 */
    @Provides @Singleton @DefaultDispatcher fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}

/** 仓储契约绑定：实现类 → domain 接口。 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    /** 书架仓储。 */
    @Binds abstract fun bookRepository(impl: DefaultBookRepository): BookRepository

    /** 公版书目录仓储。 */
    @Binds abstract fun catalogRepository(impl: DefaultCatalogRepository): CatalogRepository

    /** 离线词典仓储。 */
    @Binds abstract fun dictionaryRepository(impl: DefaultDictionaryRepository): DictionaryRepository

    /** 生词本仓储。 */
    @Binds abstract fun wordBookRepository(impl: DefaultWordBookRepository): WordBookRepository

    /** 设置仓储。 */
    @Binds abstract fun settingsRepository(impl: DefaultSettingsRepository): SettingsRepository

    /** 在线翻译仓储。 */
    @Binds abstract fun translateRepository(impl: DefaultTranslateRepository): TranslateRepository
}
