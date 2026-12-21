package com.liasse.mobile.sync

import androidx.room.Room
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.image.CoverEncoder
import com.liasse.mobile.sharedapp.logger.LogcatLogger
import com.liasse.mobile.sync.schedule.SyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SyncControllerTest {
    private lateinit var db: BookDatabase
    private lateinit var dao: BookDao
    private lateinit var remote: FakeRemoteSyncDataSource
    private lateinit var controller: SyncController
    private val scheduledNow = mutableListOf<String>()

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.bookDao()
        remote = FakeRemoteSyncDataSource()
        val engine = SyncEngine(
            db = db,
            syncDao = db.syncDao(),
            remote = remote,
            coverStorage = BookCoverStorage(context, CoverEncoder()),
            clock = Clock.fixed(Instant.ofEpochMilli(10_000), ZoneOffset.UTC),
            log = SyncLogger(LogcatLogger()),
        )
        val scheduler = object : SyncScheduler {
            override fun requestSync() = Unit

            override fun syncNow() {
                scheduledNow += "syncNow"
            }

            override fun schedulePeriodic() = Unit

            override fun cancelAll() = Unit
        }
        controller = SyncController(engine, db.syncDao(), scheduler, SyncLogger(LogcatLogger()))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun syncBeforeSignOut_uploadsEverythingAndReportsNothingLeft() = runBlocking {
        dao.saveBook(book("b1"), now = 100)

        assertEquals(0, controller.syncBeforeSignOut())
        assertNotNull(remote.books["b1"])
    }

    @Test
    fun syncBeforeSignOut_offline_reportsTheChangesThatAreStillLocal() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        dao.saveBook(book("b2"), now = 100)
        remote.offline = true

        val unsynced = controller.syncBeforeSignOut()

        assertEquals(2, unsynced)
    }

    @Test
    fun syncBeforeSignOut_rejectedRow_isReportedAsUnsynced() = runBlocking {
        dao.saveBook(book("bad"), now = 100)
        dao.saveBook(book("good"), now = 100)
        remote.rejectedBookIds += "bad"

        assertEquals(1, controller.syncBeforeSignOut())
    }

    @Test
    fun syncBeforeSignOut_timesOut_reportsTheChangesThatAreStillLocal() = runTest {
        dao.saveBook(book("b1"), now = 100)
        remote.beforeBookUpsert = { awaitCancellation() }

        assertEquals(1, controller.syncBeforeSignOut())

        remote.beforeBookUpsert = {}
        assertEquals(0, withContext(Dispatchers.Default) { controller.syncBeforeSignOut() })
        assertNotNull(remote.books["b1"])
    }

    @Test
    fun replaceLocalData_clearsTheOldAccountAndSchedulesASync() = runBlocking {
        dao.saveBook(book("b1"), now = 100)

        controller.replaceLocalData()

        assertNull(dao.getBookEntity("b1"))
        assertEquals(listOf("syncNow"), scheduledNow)
    }

    @Test
    fun clearLocalData_doesNotScheduleASync() = runBlocking {
        dao.saveBook(book("b1"), now = 100)

        controller.clearLocalData()

        assertNull(dao.getBookEntity("b1"))
        assertEquals(emptyList<String>(), scheduledNow)
    }

    private fun book(id: String) = BookEntity(id = id, title = "Dune", author = "Frank Herbert", status = "reading")
}
