package com.hfcypm.reader.core.database.dict

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.hfcypm.reader.core.model.WordEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Read-only access to the bundled ECDICT-derived dictionary (`assets/dict/word_dict.db`).
 * The asset is copied to app storage once (SQLite cannot open inside the APK),
 * then queried directly for millisecond lookups with zero network traffic.
 */
@Singleton
class DictionaryDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val lock = Any()
    private var database: SQLiteDatabase? = null

    private fun open(): SQLiteDatabase = synchronized(lock) {
        database?.takeIf { it.isOpen }?.let { return it }
        val dir = File(context.filesDir, "databases").apply { mkdirs() }
        val target = File(dir, DB_NAME)
        if (!target.exists()) {
            context.assets.open("$ASSET_DIR/$DB_NAME").use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also {
            database = it
        }
    }

    fun lookup(word: String): WordEntry? {
        val normalized = word.trim().lowercase()
        if (normalized.isEmpty()) return null
        return runCatching {
            open().query(
                "word_dict",
                COLUMNS,
                "word = ? COLLATE NOCASE",
                arrayOf(normalized),
                null, null, null, "1",
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.toEntry() else null
            }
        }.getOrNull()
    }

    fun lookupAll(words: Set<String>): Map<String, WordEntry> {
        val normalized = words.map { it.lowercase() }.filter { it.isNotBlank() }.distinct()
        if (normalized.isEmpty()) return emptyMap()
        val result = HashMap<String, WordEntry>(normalized.size)
        runCatching {
            val db = open()
            normalized.chunked(400).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                db.query(
                    "word_dict",
                    COLUMNS,
                    "word IN ($placeholders) COLLATE NOCASE",
                    chunk.toTypedArray(),
                    null, null, null,
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val entry = cursor.toEntry()
                        result[entry.word] = entry
                    }
                }
            }
        }
        return result
    }

    private fun android.database.Cursor.toEntry(): WordEntry = WordEntry(
        word = getString(getColumnIndexOrThrow("word")),
        phonetic = getString(getColumnIndexOrThrow("phonetic")).orEmpty(),
        translation = getString(getColumnIndexOrThrow("translation")).orEmpty(),
        definition = getString(getColumnIndexOrThrow("definition")).orEmpty(),
        tags = getString(getColumnIndexOrThrow("tags")).orEmpty(),
        collins = getInt(getColumnIndexOrThrow("collins")),
        frq = getInt(getColumnIndexOrThrow("frq")),
        exchange = getString(getColumnIndexOrThrow("exchange")).orEmpty(),
    )

    private companion object {
        const val ASSET_DIR = "dict"
        const val DB_NAME = "word_dict.db"
        val COLUMNS = arrayOf("word", "phonetic", "translation", "definition", "tags", "collins", "frq", "exchange")
    }
}
