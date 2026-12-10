/**
 * SeedPresets.kt — 内置预置书种子安装（core:data）
 *
 * 职责：把 APK assets/presets/ 中的分级读物安装到本地书架。
 * manifest.json 列出每本书的文件名、书名与作者。
 *
 * 设计为幂等：每本预置书有由文件名派生的稳定 id（preset_<文件名>），
 * 重复调用 [seed] 会跳过已装的书，并修复此前装了一半的残缺安装。
 */
package com.hfcypm.reader.core.data.seed

import android.content.Context
import android.util.Log
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.data.repository.BookImporter
import com.hfcypm.reader.core.domain.repository.PresetSeedResult
import com.hfcypm.reader.core.model.BookSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import javax.inject.Inject

/**
 * 从 `assets/presets/` 安装内置分级读物。
 * manifest 列出每本书的文件名、书名与作者。
 *
 * 幂等设计：每本预置书有由文件名派生的稳定 id，
 * 重复调用 [seed] 跳过已装的书并修复残缺安装。
 */
class SeedPresets @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookImporter: BookImporter,
) {

    /**
     * 执行一次种子安装。
     *
     * @return [PresetSeedResult]：本次安装/跳过/失败的书数（日志 tag 为 SeedPresets）
     */
    suspend fun seed(): PresetSeedResult = withContext(Dispatchers.IO) {
        // 读取清单文件
        val manifest = runCatching {
            context.assets.open("$ASSET_DIR/manifest.json").bufferedReader().use { it.readText() }
        }.getOrElse { error ->
            Log.w(TAG, "preset manifest unreadable", error)
            return@withContext PresetSeedResult(0, 0, 0, "manifest unreadable")
        }
        val entries = runCatching { JSONArray(manifest) }.getOrElse { error ->
            Log.w(TAG, "preset manifest invalid", error)
            return@withContext PresetSeedResult(0, 0, 0, "manifest invalid")
        }
        var installed = 0
        var skipped = 0
        var failed = 0
        val directory = File(context.filesDir, "presets").apply { mkdirs() }
        for (i in 0 until entries.length()) {
            val entry = entries.getJSONObject(i)
            val fileName = entry.getString("file")
            val title = entry.optString("title").ifBlank { fileName }
            val author = entry.optString("author")
            val bookId = presetId(fileName)
            // 幂等短路：这本书已装过（无论此前是否装全）就跳过
            if (bookImporter.exists(bookId)) {
                skipped++
                continue
            }
            // 资产 → 私有存储（文件已存在则跳过拷贝）
            val target = File(directory, fileName)
            if (!target.exists()) {
                val copied = runCatching {
                    context.assets.open("$ASSET_DIR/$fileName").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (copied.isFailure) {
                    Log.w(TAG, "preset asset copy failed: $fileName", copied.exceptionOrNull())
                    failed++
                    continue
                }
            }
            // 以稳定 id 导入（重复导入同 id 为幂等覆盖）
            val result = bookImporter.importFile(
                target,
                "$title.txt",
                BookSource.PRESET,
                author = author,
                bookId = bookId,
            )
            if (result is AppResult.Failure) {
                Log.w(TAG, "preset import failed for $fileName: ${result.error.message}")
                failed++
            } else {
                installed++
            }
        }
        Log.i(TAG, "seed finished: installed=$installed skipped=$skipped failed=$failed")
        PresetSeedResult(installed, skipped, failed)
    }

    /** 由资产文件名派生稳定 id：preset_<文件名去扩展名>。 */
    private fun presetId(fileName: String): String =
        "preset_" + fileName.substringBeforeLast('.')

    private companion object {
        /** 资产目录名。 */
        const val ASSET_DIR = "presets"

        /** 日志 tag（设备排查用 logcat -s SeedPresets）。 */
        const val TAG = "SeedPresets"
    }
}
