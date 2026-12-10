package com.hfcypm.reader.core.data.seed

import android.content.Context
import android.util.Log
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.data.repository.BookImporter
import com.hfcypm.reader.core.model.BookSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import javax.inject.Inject

/**
 * Installs the bundled graded readers from `assets/presets/` on first launch.
 * The manifest lists each file with its title and author.
 */
class SeedPresets @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookImporter: BookImporter,
) {
    suspend fun seed() = withContext(Dispatchers.IO) {
        val manifest = runCatching {
            context.assets.open("$ASSET_DIR/manifest.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext
        val entries = runCatching { JSONArray(manifest) }.getOrNull() ?: return@withContext
        val directory = File(context.filesDir, "presets").apply { mkdirs() }
        for (i in 0 until entries.length()) {
            val entry = entries.getJSONObject(i)
            val fileName = entry.getString("file")
            val title = entry.optString("title").ifBlank { fileName }
            val author = entry.optString("author")
            val target = File(directory, fileName)
            if (!target.exists()) {
                runCatching {
                    context.assets.open("$ASSET_DIR/$fileName").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
            if (target.exists()) {
                val result = bookImporter.importFile(target, "$title.txt", BookSource.PRESET, author = author)
                if (result is AppResult.Failure) {
                    Log.w(TAG, "preset import failed for $fileName: ${result.error.message}")
                }
            } else {
                Log.w(TAG, "preset asset missing: $fileName")
            }
        }
    }

    private companion object {
        const val ASSET_DIR = "presets"
        const val TAG = "SeedPresets"
    }
}
