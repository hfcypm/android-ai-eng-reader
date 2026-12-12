/**
 * ReaderDispatchers.kt — 协程调度器限定符（core:common）
 *
 * 职责：定义 IO / Default 调度器的 Hilt @Qualifier 注解，
 * 让数据层可以按需注入可替换的调度器（便于测试时替换为测试调度器）。
 */
package com.hfcypm.reader.core.common.dispatcher

import javax.inject.Qualifier

/** 标注注入 IO 调度器（用于磁盘/网络等阻塞操作）。 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** 标注注入 Default 调度器（用于 CPU 密集计算，如文本解析、可读性分析）。 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
