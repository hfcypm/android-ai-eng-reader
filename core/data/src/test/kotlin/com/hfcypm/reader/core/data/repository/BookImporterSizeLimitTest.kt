/**
 * BookImporterSizeLimitTest.kt — 导入文件大小上限测试（Robolectric）
 *
 * 验证 100MB 上限：超限文件在选择导入时直接拒绝并给出"暂不支持"提示，
 * 正常大小的文件照常导入。
 */
package com.hfcypm.reader.core.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hfcypm.reader.core.common.result.AppResult
import com.hfcypm.reader.core.database.ReaderDatabase
import com.hfcypm.reader.core.reader.BookContentStore
import com.hfcypm.reader.core.reader.LocalBookParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.RandomAccessFile

/** 文件大小上限与超限提示文案的回归测试。 */
@RunWith(RobolectricTestRunner::class)
class BookImporterSizeLimitTest {
    private lateinit var context: Context
    private lateinit var database: ReaderDatabase
    private lateinit var importer: BookImporter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, ReaderDatabase::class.java).build()
        importer = BookImporter(
            bookDao = database.bookDao(),
            bookParser = LocalBookParser(context),
            contentStore = BookContentStore(context),
            context = context,
            ioDispatcher = Dispatchers.IO,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `oversized file is rejected with unsupported message`() = runTest {
        // 稀疏文件瞬间造出 100MB+1 字节，不实际写盘
        val file = File(context.filesDir, "huge.txt")
        RandomAccessFile(file, "rw").use { it.setLength(BookImporter.MAX_IMPORT_BYTES + 1) }

        val result = importer.importFromUri(Uri.fromFile(file).toString())

        assertTrue(result is AppResult.Failure)
        result as AppResult.Failure
        assertEquals("FILE_TOO_LARGE", result.error.code)
        assertEquals(BookImporter.OVERSIZE_MESSAGE, result.error.message)
    }

    @Test
    fun `small file passes the size gate and imports`() = runTest {
        val file = File(context.filesDir, "tiny.txt")
        file.writeText("第一章 起点\n" + "阳光洒在窗台，微风翻动书页。".repeat(80))

        val result = importer.importFromUri(Uri.fromFile(file).toString())

        assertTrue("正常大小文件应导入成功：$result", result is AppResult.Success)
    }
}
