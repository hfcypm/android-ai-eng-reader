/**
 * BookRepositories.kt — 书籍仓储契约（core:domain）
 *
 * 职责：定义本地书架 [BookRepository] 与远程目录 [CatalogRepository] 的
 * 仓储接口，以及预置书安装结果模型 [PresetSeedResult]。
 * 实现类位于 core:data；上层模块只依赖本契约，不接触 Room/网络类型。
 */
package com.hfcypm.reader.core.domain.repository

import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.model.Book
import com.hfcypm.reader.core.model.BookChapter
import com.hfcypm.reader.core.model.BookImportProgress
import com.hfcypm.reader.core.model.CatalogBook
import kotlinx.coroutines.flow.Flow

/**
 * 预置书安装（种子）结果：按书为单位幂等安装。
 *
 * @param installed 本次新安装的书数
 * @param skipped 因已存在而跳过的书数
 * @param failed 安装失败的书数
 * @param error 失败时的错误描述（成功为 null）
 */
data class PresetSeedResult(
    val installed: Int,
    val skipped: Int,
    val failed: Int,
    val error: String? = null,
) {
    /** 整体是否成功（无错误且无失败条目）。 */
    val ok: Boolean get() = error == null && failed == 0
}

/** 本地书架仓储：导入、下载、预置的书籍统一入口。 */
interface BookRepository {

    /** 观察书架书籍列表流（数据库变更自动推送）。 */
    fun observeBooks(): Flow<List<Book>>

    /** 观察单本书的状态流（阅读进度等）。 */
    fun observeBook(bookId: String): Flow<Book?>

    /** 将文档复制进应用私有存储并解析为标准化章节。 */
    suspend fun importBook(
        source: String,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book>

    /** 从书架移除书籍（含本地正文文件）。 */
    suspend fun removeBook(bookId: String)

    /** 设置/取消收藏。 */
    suspend fun setFavorite(bookId: String, favorite: Boolean)

    /** 按给定 id 顺序重排书架。 */
    suspend fun reorderBookshelf(bookIds: List<String>)

    /** 加载全书标准化章节列表。 */
    suspend fun loadChapters(bookId: String): AppResult<List<BookChapter>>

    /** 更新阅读进度（百分比 + 当前章节索引）。 */
    suspend fun updateReadingProgress(bookId: String, progress: Int, chapterIndex: Int)

    /**
     * 确保全部内置预置书均已安装（幂等、稳定 id）。
     * 每次启动调用都安全：已装的预置书直接跳过，之前装了一半或
     * 数据损坏的会自愈补齐，而不是被跳过。
     */
    suspend fun ensurePresets(): PresetSeedResult
}

/** 远程公版书目录仓储（Gutendex / 古登堡计划）。 */
interface CatalogRepository {

    /** 按关键字搜索目录书籍。 */
    suspend fun search(query: String): AppResult<List<CatalogBook>>

    /** 下载目录书籍文本并导入书架。 */
    suspend fun download(
        book: CatalogBook,
        onProgress: (BookImportProgress) -> Unit = {},
    ): AppResult<Book>
}
