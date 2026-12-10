package com.hfcypm.reader.core.data.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hfcypm.reader.core.data.repository.BookImporter
import com.hfcypm.reader.core.database.ReaderDatabase
import com.hfcypm.reader.core.reader.BookContentStore
import com.hfcypm.reader.core.reader.LocalBookParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * End-to-end check of the bundled-reader pipeline the discovery and bookshelf
 * pages depend on: assets -> parse -> grade -> Room -> shelf query.
 * When this test is green but a device shows empty pages, the APK predates the
 * seeding feature; when it is red, the pipeline itself is broken.
 */
@RunWith(RobolectricTestRunner::class)
class SeedPresetsIntegrationTest {
    @Test
    fun `bundled presets are parsed, graded and stored on the shelf`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, ReaderDatabase::class.java).build()
        try {
            val dao = database.bookDao()
            val contentStore = BookContentStore(context)
            val importer = BookImporter(
                bookDao = dao,
                bookParser = LocalBookParser(context),
                contentStore = contentStore,
                context = context,
                ioDispatcher = Dispatchers.IO,
            )

            SeedPresets(context, importer).seed()

            val shelf = dao.observeShelfBooks().first()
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

            // The discovery page filters the shelf by source; the titles must be readable.
            val titles = shelf.map { it.title }
            assertTrue("titles should carry the preset names: $titles", titles.all { it.isNotBlank() })
        } finally {
            database.close()
        }
    }
}
