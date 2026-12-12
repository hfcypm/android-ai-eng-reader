/**
 * BookContentStore.kt — 章节正文文件存储（core:reader）
 *
 * 职责：把标准化章节以 JSON 文件形式存于 filesDir/book_content/<id>.json，
 * 与 Room 元数据分离，保持数据库查询轻量。
 * 写入采用"临时文件 + 重命名"的原子替换，避免写一半的脏文件。
 */
package com.hfcypm.reader.core.reader

import android.content.Context
import com.hfcypm.reader.core.model.BookChapter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** 标准化章节的文件式存储（与 Room 元数据分离）。 */
@Singleton
class BookContentStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** JSON 序列化器（容忍未知字段、保留默认值）。 */
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * 保存章节索引 JSON。先写临时文件再重命名替换（原子更新），
     * 返回目标文件。
     */
    suspend fun save(bookId: String, chapters: List<BookChapter>): File = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "book_content").apply { mkdirs() }
        val target = File(directory, "$bookId.json")
        val temporary = File(directory, "$bookId.json.tmp")
        temporary.writeText(json.encodeToString(ChapterEnvelope.serializer(), ChapterEnvelope(chapters)))
        if (!temporary.renameTo(target)) {
            // 某些文件系统 rename 跨设备会失败：退化为覆盖复制
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
        target
    }

    /** 读取章节索引；文件不存在/解析失败/内容为空时返回 null（触发上层自愈）。 */
    suspend fun load(bookId: String): List<BookChapter>? = withContext(Dispatchers.IO) {
        val target = File(File(context.filesDir, "book_content"), "$bookId.json")
        if (!target.exists()) return@withContext null
        runCatching {
            json.decodeFromString(ChapterEnvelope.serializer(), target.readText()).chapters
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    /** 删除章节索引（含临时文件）。 */
    fun delete(bookId: String) {
        File(File(context.filesDir, "book_content"), "$bookId.json").delete()
        File(File(context.filesDir, "book_content"), "$bookId.json.tmp").delete()
    }
}

/** 章节列表的 JSON 包络结构。 */
@Serializable
private data class ChapterEnvelope(val chapters: List<BookChapter>)
