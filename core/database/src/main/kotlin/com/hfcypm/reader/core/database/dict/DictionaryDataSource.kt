/**
 * DictionaryDataSource.kt — 离线词典数据源（core:database）
 *
 * 职责：只读访问内置 ECDICT 精简词库（assets/dict/word_dict.db）。
 * SQLite 无法直接打开 APK 内文件，因此首次使用时把资产库拷贝到
 * 应用存储（filesDir/databases/），之后本地查询——毫秒级响应、零网络流量。
 */
package com.hfcypm.reader.core.database.dict

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.hfcypm.reader.core.model.WordEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 内置 ECDICT 精简词典（assets/dict/word_dict.db）的只读访问。
 * 资产库一次性拷贝到应用存储（SQLite 无法打开 APK 内文件），
 * 之后直接本地查询：毫秒级点词、零网络流量。
 */
@Singleton
class DictionaryDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** 数据库连接的同步锁（防止并发首次打开时重复拷贝）。 */
    private val lock = Any()

    /** 已打开的数据库连接缓存。 */
    private var database: SQLiteDatabase? = null

    /** 打开（必要时先拷贝资产库）并缓存只读连接。 */
    private fun open(): SQLiteDatabase = synchronized(lock) {
        database?.takeIf { it.isOpen }?.let { return it }
        val dir = File(context.filesDir, "databases").apply { mkdirs() }
        val target = File(dir, DB_NAME)
        // 首次使用：把 assets 中的词库拷贝到应用私有存储
        if (!target.exists()) {
            context.assets.open("$ASSET_DIR/$DB_NAME").use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also {
            database = it
        }
    }

    /** 查询单词释义（忽略大小写）；未收录或异常时返回 null。 */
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

    /**
     * 批量查询（供生词透视高亮使用）。
     * 按 400 词一批拼 IN 子句查询，规避 SQLite 变量数上限（999）；
     * 未收录的词不出现在结果 Map 中。
     */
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

    /** 游标当前行 → 词条模型（空值统一转为空串）。 */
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
        /** 资产目录名。 */
        const val ASSET_DIR = "dict"

        /** 词库文件名。 */
        const val DB_NAME = "word_dict.db"

        /** 查询列清单。 */
        val COLUMNS = arrayOf("word", "phonetic", "translation", "definition", "tags", "collins", "frq", "exchange")
    }
}
