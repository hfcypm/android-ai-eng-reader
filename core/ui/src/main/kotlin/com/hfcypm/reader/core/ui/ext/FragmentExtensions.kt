/**
 * FragmentExtensions.kt — Fragment 生命周期协程扩展（core:ui）
 *
 * 职责：提供与视图生命周期绑定的收集工具：仅在 Fragment 视图
 * 至少 STARTED 时收集 UI 状态，避免后台泄漏与无效刷新。
 */
package com.hfcypm.reader.core.ui.ext

import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 仅在 Fragment 视图处于 STARTED 及以上时收集 UI 状态。 */
fun Fragment.launchAndRepeatOnStarted(block: suspend CoroutineScope.() -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED, block)
    }
}
