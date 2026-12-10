/**
 * ReaderApplication.kt — 应用程序入口（Application 层）
 *
 * 职责：Hilt 依赖注入的 Application 入口。全局启动逻辑
 * （如词典数据库拷贝、预置书种子等）都从这里注册开始。
 */
package com.hfcypm.reader

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Hilt 应用入口；全局启动任务统一在此注册。 */
@HiltAndroidApp
class ReaderApplication : Application()
