/**
 * MainDispatcherRule.kt — 测试用主线程调度器规则（core:testing）
 *
 * 职责：JVM ViewModel 测试中用 [TestDispatcher] 替换 Dispatchers.Main。
 * 需把同一个调度器传给 `runTest { ... }`，保证任务共享一个调度器。
 */
package com.hfcypm.reader.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * 用 [TestDispatcher] 替换 `Dispatchers.Main` 供 JVM ViewModel 测试使用。
 * 请把同一调度器传给 `runTest { ... }`，让任务共享一个调度器。
 */
class MainDispatcherRule(
    /** 测试调度器（StandardTestDispatcher：显式推进执行）。 */
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    /** 测试开始前安装测试主线程调度器。 */
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    /** 测试结束后恢复真实主线程调度器。 */
    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
