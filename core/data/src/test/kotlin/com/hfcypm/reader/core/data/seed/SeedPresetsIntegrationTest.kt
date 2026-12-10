/**
 * SeedPresetsIntegrationTest.kt — 预置书种子集成测试（Robolectric）
 *
 * 安装管线、幂等重跑、残缺自愈与领域路径 observeBooks 验证。
 */
package com.hfcypm.reader.core.data.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hfcypm.reader.core.data.repository.BookImporter
import com.hfcypm.reader.core.data.repository.DefaultBookRepository
import com.hfcypm.reader.core.database.ReaderDatabase
import com.hfcypm.reader.core.database.entity.BookEntity
import com.hfcypm.reader.core.reader.BookContentStore
import com.hfcypm.reader.core.reader.LocalBookParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * End-to-end check of the bundled-reader pipeline the discovery and bookshelf
 * pages depend on: assets -> parse -> grade -> Room -> shelf query.
 * When this test is green but a device shows empty pages, the installed APK
 * predates the seeding feature (check the SeedPresets logcat tag); when it is
 * red, the pipeline itself is broken.
 */
@RunWith(RobolectricTestRunner::class)
class SeedPresetsIntegrationTest {
    private lateinit var context: Context
    private lateinit var database: ReaderDatabase
    private lateinit var contentStore: BookContentStore
    private lateinit var importer: BookImporter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, ReaderDatabase::class.java).build()
        contentStore = BookContentStore(context)
        importer = BookImporter(
            bookDao = database.bookDao(),
            bookParser = LocalBookParser(context),
            contentStore = contentStore,
            context = context,
            ioDispatcher = Dispatchers.IO,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `bundled presets are parsed, graded and stored on the shelf`() = runTest {
        SeedPresets(context, importer).seed()

        val shelf = database.bookDao().observeShelfBooks().first()
        assertEquals("all bundled presets should land on the shelf", 3, shelf.size)
        shelf.forEach { book ->
            assertEquals("PRESET", book.source)
            assertTrue("${book.title}: chapters", book.chapterCount >= 1)
            assertTrue("${book.title}: words", book.wordCount > 1000)
            assertTrue("${book.title}: difficulty", book.difficultyLevel.isNotBlank())
            assertTrue("${book.title}: path", book.localPath.isNotBlank())
            val chapters = contentStore.load(book.id)
            assertNotNull("${book.title}: content cache", chapters)
        }
        val titles = shelf.map { it.title }
        assertTrue("titles should carry the preset names: $titles", titles.all { it.isNotBlank() })
    }

    @Test
    fun `seeding is idempotent - a second run installs nothing and duplicates nothing`() = runTest {
        val seeder = SeedPresets(context, importer)
        val first = seeder.seed()
        val second = seeder.seed()

        assertEquals(3, first.installed)
        assertEquals("second run must skip all presets", 3, second.skipped)
        assertEquals(0, second.installed)
        assertEquals(3, database.bookDao().count())
    }

    @Test
    fun `stray rows do not block preset install - shelf self-heals`() = runTest {
        // Simulates a device with leftover rows from an earlier/partial install:
        // the old count() > 0 gate skipped seeding forever and left an empty shelf.
        database.bookDao().upsert(
            BookEntity(
                id = "stray_row",
                title = "Broken import",
                author = "",
                summary = "",
                category = "",
                coverColor = 0xFF3F5968,
                progress = 0,
                totalMinutes = 1,
                isFavorite = false,
                format = "TXT",
                localPath = "",
                isInBookshelf = false,
                chapterCount = 0,
                wordCount = 0,
                importedAt = 0,
                lastReadChapter = 0,
                shelfOrder = 0,
                source = "LOCAL",
                difficultyScore = 0.0,
                difficultyLevel = "INTERMEDIATE",
            ),
        )

        val result = SeedPresets(context, importer).seed()
        assertTrue(result.ok)

        val shelf = database.bookDao().observeShelfBooks().first()
        assertEquals("presets must appear despite stray rows", 3, shelf.size)
        assertEquals("stray row preserved, no duplicates", 4, database.bookDao().count())
    }

    @Test
    fun `domain repository path delivers presets to the shelf flow the UI collects`() = runTest {
        val repository = DefaultBookRepository(
            bookDao = database.bookDao(),
            bookImporter = importer,
            seedPresets = SeedPresets(context, importer),
            bookParser = LocalBookParser(context),
            contentStore = contentStore,
            ioDispatcher = Dispatchers.IO,
        )

        val result = repository.ensurePresets()
        assertTrue("seed should succeed: $result", result.ok)

        val books = repository.observeBooks().first()
        assertEquals(3, books.size)
        assertTrue(books.all { it.source.name == "PRESET" })
        assertTrue(books.all { it.isInBookshelf })
        assertTrue(books.all { it.title.isNotBlank() })
    }
}
