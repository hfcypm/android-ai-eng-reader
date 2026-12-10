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
 * Installs the bundled graded readers from `assets/presets/`.
 * The manifest lists each file with its title and author.
 *
 * Idempotent by design: every preset has a stable id derived from its file name,
 * so calling [seed] again skips installed books and repairs a partial install.
 */
class SeedPresets @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookImporter: BookImporter,
) {
    suspend fun seed(): PresetSeedResult = withContext(Dispatchers.IO) {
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
            if (bookImporter.exists(bookId)) {
                skipped++
                continue
            }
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

    private fun presetId(fileName: String): String =
        "preset_" + fileName.substringBeforeLast('.')

    private companion object {
        const val ASSET_DIR = "presets"
        const val TAG = "SeedPresets"
    }
}
