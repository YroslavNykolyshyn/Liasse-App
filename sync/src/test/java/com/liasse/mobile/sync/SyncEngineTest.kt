package com.liasse.mobile.sync

import androidx.room.Room
import com.liasse.mobile.api.cloud.sync.RemoteBook
import com.liasse.mobile.api.cloud.sync.RemoteGenre
import com.liasse.mobile.api.cloud.sync.RemoteReadingSession
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.image.CoverEncoder
import com.liasse.mobile.sharedapp.logger.LogcatLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SyncEngineTest {
    private lateinit var db: BookDatabase
    private lateinit var dao: BookDao
    private lateinit var remote: FakeRemoteSyncDataSource
    private lateinit var engine: SyncEngine
    private val clock = MutableClock(NOW)

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.bookDao()
        remote = FakeRemoteSyncDataSource()
        engine = SyncEngine(
            db = db,
            syncDao = db.syncDao(),
            remote = remote,
            coverStorage = BookCoverStorage(context, CoverEncoder()),
            clock = clock,
            log = SyncLogger(LogcatLogger()),
        )
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun notSignedIn_doesNothing() = runBlocking {
        remote.userId = null
        dao.saveBook(book("b1"), now = 100)

        assertEquals(SyncResult.NotSignedIn, engine.sync())
        assertTrue(remote.books.isEmpty())
    }

    @Test
    fun sync_doesNotWorkOnTheCallersThread() = runBlocking {
        val caller = Thread.currentThread()
        var worker: Thread? = null
        remote.beforeBooksChangedSince = { worker = Thread.currentThread() }

        engine.sync()

        assertNotNull(worker)
        assertTrue(worker !== caller)
    }

    @Test
    fun firstSync_claimsTheDeviceForTheSignedInAccount() = runBlocking {
        engine.sync()

        assertEquals("user-a", db.syncDao().getMeta("owner_user_id"))
        assertEquals(NOW.toString(), db.syncDao().getMeta("last_synced_at"))
    }

    @Test
    fun otherAccountSignedIn_doesNotUploadOrDownload() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        engine.sync()
        dao.saveBook(book("b2"), now = 200)
        remote.userId = "user-b"
        remote.books["b3"] = remoteBook("b3")

        assertEquals(SyncResult.OtherAccountData, engine.sync())

        assertTrue(engine.otherAccountData.value)
        assertNull(remote.books["b2"])
        assertNull(dao.getBookEntity("b3"))
        assertTrue(localBook("b2").dirty)
    }

    @Test
    fun ownerSignsBackIn_syncsAgain() = runBlocking {
        engine.sync()
        remote.userId = "user-b"
        engine.sync()
        remote.userId = "user-a"

        assertEquals(SyncResult.Synced(rejectedRows = 0), engine.sync())
        assertFalse(engine.otherAccountData.value)
    }

    @Test
    fun clearLocalData_removesEverythingAndKeepsOnlyBuiltInGenres() = runBlocking {
        dao.insertBookEnsuringGenre(book("b1"), genre("poetry", "Poetry"), now = 100)
        db.readingSessionDao().insert(session("s1", "b1"))
        engine.sync()
        val covers = java.io.File(RuntimeEnvironment.getApplication().filesDir, "covers")
        covers.mkdirs()
        java.io.File(covers, "a.jpg").writeText("x")

        engine.clearLocalData()

        assertNull(dao.getBookEntity("b1"))
        assertNull(db.syncDao().getSession("s1"))
        assertNull(db.syncDao().getGenre("poetry"))
        assertNull(db.syncDao().getMeta("owner_user_id"))
        assertNull(db.syncDao().getMeta("pull_cursor_books"))
        assertFalse(covers.exists())
        assertEquals(
            com.liasse.mobile.model.BookGenres.ordered.toSet(),
            db.syncDao().genresToPush(now = NOW).map { it.id }.toSet(),
        )
    }

    @Test
    fun clearLocalData_letsAnotherAccountSyncAndTakeOver() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        engine.sync()
        remote.userId = "user-b"
        assertEquals(SyncResult.OtherAccountData, engine.sync())
        remote.books.clear()
        remote.books["b9"] = remoteBook("b9")

        engine.clearLocalData()

        assertFalse(engine.otherAccountData.value)
        assertEquals(SyncResult.Synced(rejectedRows = 0), engine.sync())
        assertEquals("user-b", db.syncDao().getMeta("owner_user_id"))
        assertNull(dao.getBookEntity("b1"))
        assertNotNull(dao.getBookEntity("b9"))
    }

    @Test
    fun push_uploadsEveryTableAndMarksRowsClean() = runBlocking {
        dao.insertBookEnsuringGenre(book("b1"), genre("poetry", "Poetry"), now = 100)
        db.readingSessionDao().insert(session("s1", "b1"))

        assertEquals(SyncResult.Synced(rejectedRows = 0), engine.sync())

        assertEquals("Poetry", remote.genres["poetry"]?.name)
        assertEquals("poetry", remote.books["b1"]?.genreId)
        assertEquals(100L, remote.books["b1"]?.clientUpdatedAt)
        assertEquals("b1", remote.sessions["s1"]?.bookId)
        assertFalse(localBook("b1").dirty)
        assertFalse(requireNotNull(db.syncDao().getGenre("poetry")).dirty)
        assertFalse(requireNotNull(db.syncDao().getSession("s1")).dirty)
    }

    @Test
    fun push_keepsRowDirtyWhenItChangesDuringUpload() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        remote.beforeBookUpsert = { dao.toggleFavorite("b1", now = 200) }

        engine.sync()

        assertTrue(localBook("b1").dirty)
        assertEquals(200L, localBook("b1").updatedAt)
    }

    @Test
    fun push_removesTombstonesOnceTheDeleteIsUploaded() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        db.readingSessionDao().insert(session("s1", "b1"))
        engine.sync()

        dao.deleteBook("b1", now = 200)
        engine.sync()

        assertNull(dao.getBookEntity("b1"))
        assertNull(db.syncDao().getSession("s1"))
        assertNotNull(remote.books["b1"]?.deletedAt)
        assertNotNull(remote.sessions["s1"]?.deletedAt)
    }

    @Test
    fun push_changeOlderThanServerRow_isReplacedByServerRow() = runBlocking {
        remote.books["b1"] = remoteBook("b1", title = "Newer title", clientUpdatedAt = 500)
        engine.sync()
        remote.advanceMinutes(10)
        remote.books["b2"] = remoteBook("b2")
        engine.sync()
        olderLocalChange("b1", title = "Stale title", at = 300)

        engine.sync()

        assertEquals("Newer title", localBook("b1").title)
        assertFalse(localBook("b1").dirty)
        assertEquals("Newer title", remote.books["b1"]?.title)
    }

    @Test
    fun push_fetchOfNewerServerRowsFails_keepsThemDirtyAndFixesThemNextSync() = runBlocking {
        remote.books["b1"] = remoteBook("b1", title = "Newer title", clientUpdatedAt = 500)
        engine.sync()
        remote.advanceMinutes(10)
        remote.books["b2"] = remoteBook("b2")
        engine.sync()
        olderLocalChange("b1", title = "Stale title", at = 300)
        remote.fetchByIdsFails = true

        val failure = runCatching { engine.sync() }.exceptionOrNull()

        assertTrue(failure is java.io.IOException)
        assertTrue(localBook("b1").dirty)

        remote.fetchByIdsFails = false
        engine.sync()

        assertEquals("Newer title", localBook("b1").title)
        assertFalse(localBook("b1").dirty)
    }

    @Test
    fun push_connectionLostAfterTheFirstBatch_keepsOnlyTheUnsentRowsDirty() = runBlocking {
        (1..250).forEach { dao.saveBook(book("b$it"), now = 100) }
        var batches = 0
        remote.beforeBookUpsert = {
            if (++batches == 2) throw IOException("connection lost")
        }

        val error = runCatching { engine.sync() }.exceptionOrNull()

        assertTrue(error is IOException)
        assertEquals(200, remote.books.size)
        assertEquals(50, db.syncDao().dirtyBooks().size)

        remote.beforeBookUpsert = {}
        remote.pushedBookIds.clear()
        engine.sync()

        assertEquals(50, remote.pushedBookIds.size)
        assertEquals(250, remote.books.size)
        assertTrue(db.syncDao().dirtyBooks().isEmpty())
    }

    @Test
    fun sync_cancelledDuringPush_keepsTheRowDirtyAndSendsItNextTime() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        val uploading = CompletableDeferred<Unit>()
        remote.beforeBookUpsert = {
            uploading.complete(Unit)
            awaitCancellation()
        }

        val sync = launch { engine.sync() }
        uploading.await()
        sync.cancelAndJoin()

        assertFalse(engine.isSyncing.value)
        assertTrue(localBook("b1").dirty)
        assertNull(remote.books["b1"])

        remote.beforeBookUpsert = {}
        engine.sync()

        assertFalse(localBook("b1").dirty)
        assertNotNull(remote.books["b1"])
    }

    @Test
    fun push_manyRowsWithNewerServerVersions_areFetchedInRequestsOfAtMost100() = runBlocking {
        val ids = (1..150).map { "b$it" }
        ids.forEach { remote.books[it] = remoteBook(it, title = "Server $it", clientUpdatedAt = 500) }
        engine.sync()
        remote.advanceMinutes(10)
        remote.books["late"] = remoteBook("late")
        engine.sync()
        ids.forEach { olderLocalChange(it, title = "Stale", at = 300) }
        remote.fetchedIdRequestSizes.clear()

        engine.sync()

        assertEquals(150, remote.fetchedIdRequestSizes.sum())
        assertTrue(remote.fetchedIdRequestSizes.all { it <= 100 })
        ids.forEach {
            assertEquals("Server $it", localBook(it).title)
            assertFalse(localBook(it).dirty)
        }
    }

    @Test
    fun push_editAfterPullingANewerServerVersion_winsEvenWhenTheClockIsBehind() = runBlocking {
        remote.books["b1"] = remoteBook("b1", title = "Server title", clientUpdatedAt = 500)
        engine.sync()

        dao.saveBook(localBook("b1").copy(title = "My edit"), now = 300)
        engine.sync()

        assertEquals("My edit", remote.books["b1"]?.title)
        assertEquals("My edit", localBook("b1").title)
        assertFalse(localBook("b1").dirty)
    }

    @Test
    fun push_newerLocalChangeOverwritesServer() = runBlocking {
        remote.books["b1"] = remoteBook("b1", title = "Old title", clientUpdatedAt = 100)
        dao.saveBook(book("b1", title = "New title"), now = 300)

        engine.sync()

        assertEquals("New title", remote.books["b1"]?.title)
        assertEquals("New title", localBook("b1").title)
    }

    @Test
    fun push_rejectedRowStaysDirtyAndOthersAreUploaded() = runBlocking {
        dao.saveBook(book("bad"), now = 100)
        dao.saveBook(book("good"), now = 100)
        remote.rejectedBookIds += "bad"

        val result = engine.sync()

        assertEquals(SyncResult.Synced(rejectedRows = 1), result)
        assertTrue(localBook("bad").dirty)
        assertFalse(localBook("good").dirty)
        assertNotNull(remote.books["good"])
    }

    @Test
    fun push_rejectedRow_waitsBeforeItIsPushedAgain() = runBlocking {
        dao.saveBook(book("bad"), now = 100)
        remote.rejectedBookIds += "bad"
        engine.sync()
        remote.pushedBookIds.clear()

        engine.sync()

        assertEquals(emptyList<String>(), remote.pushedBookIds)
        val bad = localBook("bad")
        assertTrue(bad.dirty)
        assertEquals(1, bad.syncAttempts)
        assertEquals("23514", bad.syncError)
        assertEquals(NOW + MINUTE, bad.nextSyncAt)
    }

    @Test
    fun push_rejectedRow_isPushedAgainAfterItsDelayAndWaitsTwiceAsLong() = runBlocking {
        dao.saveBook(book("bad"), now = 100)
        remote.rejectedBookIds += "bad"
        engine.sync()
        remote.pushedBookIds.clear()

        clock.millis = NOW + MINUTE
        engine.sync()

        assertEquals(setOf("bad"), remote.pushedBookIds.toSet())
        assertEquals(2, localBook("bad").syncAttempts)
        assertEquals(NOW + 3 * MINUTE, localBook("bad").nextSyncAt)
    }

    @Test
    fun push_rejectedRowEditedLocally_isPushedAtOnce() = runBlocking {
        dao.saveBook(book("bad"), now = 100)
        remote.rejectedBookIds += "bad"
        engine.sync()
        remote.rejectedBookIds.clear()

        dao.saveBook(localBook("bad").copy(title = "Fixed"), now = 200)
        engine.sync()

        assertEquals("Fixed", remote.books["bad"]?.title)
        val fixed = localBook("bad")
        assertFalse(fixed.dirty)
        assertEquals(0, fixed.syncAttempts)
        assertNull(fixed.syncError)
        assertNull(fixed.nextSyncAt)
    }

    @Test
    fun retryDelay_doublesFromOneMinuteUpToOneDay() {
        assertEquals(MINUTE, retryDelayMillis(1))
        assertEquals(2 * MINUTE, retryDelayMillis(2))
        assertEquals(1024 * MINUTE, retryDelayMillis(11))
        assertEquals(24 * 60 * MINUTE, retryDelayMillis(12))
        assertEquals(24 * 60 * MINUTE, retryDelayMillis(1_000))
    }

    @Test
    fun push_genreNameTakenOnServer_isMergedIntoServerGenre() = runBlocking {
        remote.genres["remote-poetry"] = remoteGenre("remote-poetry", "Poetry")
        dao.insertBookEnsuringGenre(book("b1"), genre("local-poetry", "Poetry"), now = 100)

        engine.sync()

        val merged = requireNotNull(db.syncDao().getGenre("local-poetry"))
        assertEquals("Poetry (local-poetry)", merged.name)
        assertNotNull(merged.deletedAt)
        assertTrue(merged.dirty)
        assertEquals("remote-poetry", localBook("b1").genreId)
        assertEquals("remote-poetry", remote.books["b1"]?.genreId)
        assertNull(remote.genres["local-poetry"])
    }

    @Test
    fun push_secondActiveSession_isEndedLocally() = runBlocking {
        remote.books["b2"] = remoteBook("b2")
        remote.sessions["s-remote"] = remoteSession("s-remote", "b2")
        dao.saveBook(book("b1", currentPage = 40), now = 100)
        db.readingSessionDao().insert(session("s-local", "b1"))

        engine.sync()

        val local = requireNotNull(db.syncDao().getSession("s-local"))
        assertEquals(NOW, local.endedAt)
        assertEquals(40L, local.endPage)
        assertFalse(local.dirty)
        assertEquals(NOW, remote.sessions["s-local"]?.endedAt)
        assertEquals("s-remote", db.readingSessionDao().getActive()?.id)
    }

    @Test
    fun pull_addsRemoteRowsAndRemembersCursor() = runBlocking {
        remote.genres["fantasy"] = remoteGenre("fantasy", "Fantasy", isCustom = false)
        remote.books["b1"] = remoteBook("b1", genreId = "fantasy", favorite = true)
        remote.sessions["s1"] = remoteSession("s1", "b1", endedAt = 5)

        engine.sync()

        val book = requireNotNull(dao.getBookById("b1"))
        assertEquals("fantasy", book.genre?.id)
        assertEquals(true, book.book.favorite)
        assertFalse(book.book.dirty)
        assertEquals("b1", db.syncDao().getSession("s1")?.bookId)
        assertNotNull(db.syncDao().getMeta("pull_cursor_books"))
    }

    @Test
    fun pull_remoteDelete_removesLocalBookAndSessions() = runBlocking {
        remote.books["b1"] = remoteBook("b1")
        remote.sessions["s1"] = remoteSession("s1", "b1", endedAt = 5)
        engine.sync()

        remote.books["b1"] = remoteBook("b1", clientUpdatedAt = 200, deletedAt = "2027-01-01T00:00:01Z")
        engine.sync()

        assertNull(dao.getBookEntity("b1"))
        assertNull(db.syncDao().getSession("s1"))
    }

    @Test
    fun pull_bookWithUnknownGenre_isKeptWithoutGenre() = runBlocking {
        remote.books["b1"] = remoteBook("b1", genreId = "missing")

        engine.sync()

        assertNull(localBook("b1").genreId)
    }

    @Test
    fun pull_bookWhoseGenreWasCreatedAfterTheGenrePull_keepsItsGenre() = runBlocking {
        remote.beforeBooksChangedSince = {
            remote.genres["late"] = remoteGenre("late", "Late genre")
            remote.books["b1"] = remoteBook("b1", genreId = "late")
        }

        engine.sync()

        assertEquals("late", localBook("b1").genreId)
        assertEquals("Late genre", db.syncDao().getGenre("late")?.name)
    }

    @Test
    fun pull_sessionWhoseBookWasCreatedAfterTheBookPull_isSaved() = runBlocking {
        remote.beforeSessionsChangedSince = {
            remote.genres["late"] = remoteGenre("late", "Late genre")
            remote.books["b1"] = remoteBook("b1", genreId = "late")
            remote.sessions["s1"] = remoteSession("s1", "b1", endedAt = 5)
        }

        engine.sync()

        assertEquals("b1", db.syncDao().getSession("s1")?.bookId)
        assertEquals("late", localBook("b1").genreId)
    }

    @Test
    fun pull_remoteGenreWithLocalName_takesOverLocalGenre() = runBlocking {
        dao.insertBookEnsuringGenre(book("b1"), genre("local-poetry", "Poetry"), now = 100)
        engine.sync()
        db.openHelper.writableDatabase.execSQL("UPDATE book_genres SET dirty = 0")
        remote.genres.remove("local-poetry")
        remote.genres["remote-poetry"] = remoteGenre("remote-poetry", "Poetry")

        engine.sync()

        val merged = requireNotNull(db.syncDao().getGenre("local-poetry"))
        assertEquals("Poetry (local-poetry)", merged.name)
        assertNotNull(merged.deletedAt)
        assertTrue(merged.dirty)
        assertEquals("remote-poetry", localBook("b1").genreId)
    }

    @Test
    fun twoDevices_genresThatDifferOnlyInCase_endUpAsOneGenre() = runBlocking {
        val other = otherDevice()
        try {
            dao.insertBookEnsuringGenre(book("b1"), genre("a-sci-fi", "sci-fi"), now = 100)
            other.db.bookDao().insertBookEnsuringGenre(book("b2"), genre("b-sci-fi", "Sci-Fi"), now = 100)

            repeat(2) {
                engine.sync()
                other.engine.sync()
            }

            for (device in listOf(db, other.db)) {
                assertEquals(listOf("a-sci-fi"), liveGenreIdsNamed(device, "sci-fi"))
                assertEquals("a-sci-fi", device.bookDao().getBookEntity("b1")?.genreId)
                assertEquals("a-sci-fi", device.bookDao().getBookEntity("b2")?.genreId)
            }
            assertEquals(listOf("a-sci-fi"), liveRemoteGenreIdsNamed("sci-fi"))
        } finally {
            other.db.close()
        }
    }

    @Test
    fun twoDevices_syncedGenreRenamedToANameTakenInAnotherCase_isMergedOnBothDevices() = runBlocking {
        val other = otherDevice()
        try {
            dao.insertBookEnsuringGenre(book("b1"), genre("g1", "Poetry"), now = 100)
            engine.sync()
            other.engine.sync()
            other.db.bookDao().insertBookEnsuringGenre(book("b2"), genre("g2", "drama"), now = 200)
            other.engine.sync()

            dao.renameGenre("g1", "Drama", now = 300)
            repeat(2) {
                engine.sync()
                other.engine.sync()
            }

            for (device in listOf(db, other.db)) {
                assertNull(device.syncDao().getGenre("g1"))
                assertEquals(listOf("g2"), liveGenreIdsNamed(device, "drama"))
                assertEquals("g2", device.bookDao().getBookEntity("b1")?.genreId)
                assertEquals("g2", device.bookDao().getBookEntity("b2")?.genreId)
            }
            assertNotNull(remote.genres["g1"]?.deletedAt)
            assertEquals(listOf("g2"), liveRemoteGenreIdsNamed("drama"))
        } finally {
            other.db.close()
        }
    }

    @Test
    fun pull_pagesThroughManyRowsWithTheSameTimestamp() = runBlocking {
        engine.pageSize = 3
        val stamp = remote.nextTimestamp()
        repeat(7) { i -> remote.genres["g$i"] = remoteGenre("g$i", "Genre $i").copy(updatedAt = stamp) }

        engine.sync()

        assertEquals(7, (0 until 7).count { db.syncDao().getGenre("g$it") != null })
    }

    @Test
    fun push_uploadsLocalCoverAndSendsItsObjectPath() = runBlocking {
        val file = coverFile("cover".toByteArray())
        dao.saveBook(book("b1").copy(coverPath = file), now = 100)

        engine.sync()

        val objectPath = requireNotNull(remote.books.getValue("b1").coverObjectPath)
        assertTrue(objectPath.startsWith("user-a/b1/"))
        assertEquals("cover", String(remote.covers.getValue(objectPath)))
        assertEquals(objectPath, localBook("b1").coverObjectPath)
        assertFalse(localBook("b1").dirty)
    }

    @Test
    fun push_refusedCover_doesNotStopTheSync() = runBlocking {
        remote.coverLimitBytes = 3
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        dao.saveBook(book("b2"), now = 100)
        remote.books["b3"] = remoteBook("b3")

        val result = engine.sync()

        assertEquals(SyncResult.Synced(rejectedRows = 0), result)
        assertTrue(remote.covers.isEmpty())
        assertEquals(null, remote.books.getValue("b1").coverObjectPath)
        assertTrue("b2" in remote.books)
        assertTrue(dao.getBookEntity("b3") != null)
        assertEquals(null, localBook("b1").coverObjectPath)
        assertTrue(localBook("b1").coverPath != null)
        assertFalse(localBook("b1").dirty)
    }

    @Test
    fun push_refusedCover_isNotUploadedAgainOnTheNextSync() = runBlocking {
        remote.coverLimitBytes = 3
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)

        repeat(3) { engine.sync() }

        assertEquals(1, remote.coverUploadAttempts)
    }

    @Test
    fun push_refusedCover_isNotUploadedAgainAfterEditsHereOrOnAnotherDevice() = runBlocking {
        remote.coverLimitBytes = 3
        val book = book("b1").copy(coverPath = coverFile("cover".toByteArray()))
        dao.saveBook(book, now = 100)
        engine.sync()

        dao.saveBook(book.copy(title = "Edited here"), now = 200)
        engine.sync()
        remote.books["b1"] = remoteBook("b1", clientUpdatedAt = 300)
        engine.sync()
        engine.sync()

        assertEquals(1, remote.coverUploadAttempts)
        assertEquals(300L, localBook("b1").updatedAt)
    }

    @Test
    fun push_newCoverAfterARefusedOne_isUploadedAtOnce() = runBlocking {
        remote.coverLimitBytes = 3
        val book = book("b1").copy(coverPath = coverFile("cover".toByteArray()))
        dao.saveBook(book, now = 100)
        engine.sync()

        dao.saveBook(book.copy(coverPath = coverFile("new".toByteArray())), now = 200)
        engine.sync()

        val objectPath = requireNotNull(remote.books.getValue("b1").coverObjectPath)
        assertEquals("new", String(remote.covers.getValue(objectPath)))
    }

    @Test
    fun push_refusedCover_isTriedAgainAfterADay() = runBlocking {
        remote.coverLimitBytes = 3
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        engine.sync()

        remote.coverLimitBytes = Int.MAX_VALUE
        clock.millis = NOW + 24 * 60 * MINUTE
        engine.sync()

        val objectPath = requireNotNull(remote.books.getValue("b1").coverObjectPath)
        assertEquals("cover", String(remote.covers.getValue(objectPath)))
    }

    @Test
    fun push_coverUploadWhileOffline_failsTheSync() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        remote.offline = true

        val failure = runCatching { engine.sync() }.exceptionOrNull()

        assertTrue(failure is java.io.IOException)
        assertTrue(localBook("b1").dirty)
    }

    @Test
    fun push_notAllowed_stopsTheSyncWithoutMarkingRows() = runBlocking {
        dao.insertBookEnsuringGenre(book("b1"), genre("poetry", "Poetry"), now = 100)
        remote.notAllowed = true

        val result = engine.sync()

        assertEquals(SyncResult.NotAllowed, result)
        assertEquals(emptyList<String>(), remote.pushedBookIds)
        val local = localBook("b1")
        assertTrue(local.dirty)
        assertEquals(0, local.syncAttempts)
        assertNull(local.syncError)
        assertNull(local.nextSyncAt)
        assertNull(db.syncDao().getMeta("last_synced_at"))
    }

    @Test
    fun pull_notAllowed_stopsTheSync() = runBlocking {
        engine.sync()
        remote.notAllowed = true

        assertEquals(SyncResult.NotAllowed, engine.sync())
    }

    @Test
    fun push_serverOutage_failsTheSyncWithoutMarkingRows() = runBlocking {
        dao.saveBook(book("b1"), now = 100)
        remote.offline = true

        val failure = runCatching { engine.sync() }.exceptionOrNull()

        assertTrue(failure is java.io.IOException)
        assertEquals(0, localBook("b1").syncAttempts)
        assertNull(localBook("b1").nextSyncAt)

        remote.offline = false
        engine.sync()

        assertFalse(localBook("b1").dirty)
        assertNotNull(remote.books["b1"])
    }

    @Test
    fun push_coverAlreadyUploaded_isNotUploadedAgain() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        engine.sync()
        remote.covers.clear()

        engine.sync()

        assertTrue(remote.covers.isEmpty())
    }

    @Test
    fun push_deletedBook_removesItsRemoteCover() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        engine.sync()

        dao.deleteBook("b1", now = 200)
        engine.sync()

        assertTrue(remote.covers.isEmpty())
    }

    @Test
    fun pull_downloadsCoverOfRemoteBook() = runBlocking {
        remote.covers["user-a/b1/c.jpg"] = "cover".toByteArray()
        remote.books["b1"] = remoteBook("b1", coverObjectPath = "user-a/b1/c.jpg")

        engine.sync()

        val coverName = requireNotNull(localBook("b1").coverPath)
        assertEquals(File(coverName).name, coverName)
        assertEquals("cover", storedCover(coverName).readText())
        assertFalse(localBook("b1").dirty)
    }

    @Test
    fun pull_coverReplacedRemotely_swapsLocalFile() = runBlocking {
        remote.covers["user-a/b1/old.jpg"] = "old".toByteArray()
        remote.books["b1"] = remoteBook("b1", coverObjectPath = "user-a/b1/old.jpg")
        engine.sync()
        val oldPath = requireNotNull(localBook("b1").coverPath)

        remote.covers["user-a/b1/new.jpg"] = "new".toByteArray()
        remote.books["b1"] = remoteBook("b1", clientUpdatedAt = 20, coverObjectPath = "user-a/b1/new.jpg")
        engine.sync()

        assertFalse(storedCover(oldPath).exists())
        assertEquals("new", storedCover(requireNotNull(localBook("b1").coverPath)).readText())
    }

    @Test
    fun pull_coverDownloadFails_isRetriedOnNextSync() = runBlocking {
        remote.books["b1"] = remoteBook("b1", coverObjectPath = "user-a/b1/c.jpg")
        engine.sync()
        assertNull(localBook("b1").coverPath)

        remote.covers["user-a/b1/c.jpg"] = "cover".toByteArray()
        engine.sync()

        assertNotNull(localBook("b1").coverPath)
    }

    @Test
    fun push_coverStoredWithAnOldFullPath_isStillUploaded() = runBlocking {
        val name = coverFile("cover".toByteArray())
        dao.saveBook(book("b1").copy(coverPath = "/data/user/10/com.liasse.mobile/files/covers/$name"), now = 100)

        engine.sync()

        val objectPath = requireNotNull(localBook("b1").coverObjectPath)
        assertEquals("cover", String(remote.covers.getValue(objectPath)))
    }

    @Test
    fun push_replacedCover_removesTheOldRemoteObject() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("old".toByteArray())), now = 100)
        engine.sync()
        val oldObject = requireNotNull(localBook("b1").coverObjectPath)

        dao.saveBook(localBook("b1").copy(coverPath = coverFile("new".toByteArray())), now = 200)
        engine.sync()

        val newObject = requireNotNull(localBook("b1").coverObjectPath)
        assertTrue(newObject != oldObject)
        assertEquals(setOf(newObject), remote.covers.keys)
    }

    @Test
    fun push_coverUploadedByAnotherDeviceMeanwhile_isNotRemoved() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("old".toByteArray())), now = 100)
        engine.sync()
        val oldObject = requireNotNull(localBook("b1").coverObjectPath)
        remote.afterCoverUpload = { uploaded ->
            remote.covers["user-a/b1/other-device.jpg"] = "other".toByteArray()
            remote.coverCreatedAt["user-a/b1/other-device.jpg"] = remote.coverCreatedAt.getValue(uploaded) + 1
        }

        dao.saveBook(localBook("b1").copy(coverPath = coverFile("new".toByteArray())), now = 200)
        engine.sync()

        val newObject = requireNotNull(localBook("b1").coverObjectPath)
        assertEquals(setOf(newObject, "user-a/b1/other-device.jpg"), remote.covers.keys)
        assertFalse(oldObject in remote.covers)
    }

    @Test
    fun pull_coverMissingOnServer_isNotDownloadedAgainAfterThreeRefusals() = runBlocking {
        remote.books["b1"] = remoteBook("b1", coverObjectPath = "user-a/b1/missing.jpg")

        repeat(4) { engine.sync() }

        assertEquals(List(3) { "user-a/b1/missing.jpg" }, remote.downloadedCovers)
        assertNull(localBook("b1").coverPath)
    }

    @Test
    fun pull_newCoverAfterRefusedDownloads_isDownloaded() = runBlocking {
        remote.books["b1"] = remoteBook("b1", coverObjectPath = "user-a/b1/missing.jpg")
        repeat(3) { engine.sync() }

        remote.covers["user-a/b1/new.jpg"] = "new".toByteArray()
        remote.books["b1"] = remoteBook("b1", clientUpdatedAt = 20, coverObjectPath = "user-a/b1/new.jpg")
        engine.sync()

        assertEquals("new", storedCover(requireNotNull(localBook("b1").coverPath)).readText())
    }

    @Test
    fun push_deletedBook_removesOrphanedRemoteCovers() = runBlocking {
        dao.saveBook(book("b1").copy(coverPath = coverFile("cover".toByteArray())), now = 100)
        engine.sync()
        remote.covers["user-a/b1/orphan.jpg"] = "orphan".toByteArray()

        dao.deleteBook("b1", now = 200)
        engine.sync()

        assertTrue(remote.covers.isEmpty())
    }

    private fun coverFile(bytes: ByteArray): String =
        storedCover("${UUID.randomUUID()}.jpg").apply { writeBytes(bytes) }.name

    private fun storedCover(name: String): File {
        val dir = File(RuntimeEnvironment.getApplication().filesDir, "covers").apply { mkdirs() }
        return File(dir, name)
    }

    private class Device(
        val db: BookDatabase,
        val engine: SyncEngine,
    )

    private fun otherDevice(): Device {
        val context = RuntimeEnvironment.getApplication()
        val otherDb = Room.inMemoryDatabaseBuilder(context, BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val otherEngine = SyncEngine(
            db = otherDb,
            syncDao = otherDb.syncDao(),
            remote = remote,
            coverStorage = BookCoverStorage(context, CoverEncoder()),
            clock = clock,
            log = SyncLogger(LogcatLogger()),
        )
        return Device(otherDb, otherEngine)
    }

    private fun liveRemoteGenreIdsNamed(name: String): List<String> =
        remote.genres.values.filter { it.deletedAt == null && it.name.equals(name, ignoreCase = true) }.map { it.id }

    private fun liveGenreIdsNamed(
        device: BookDatabase,
        name: String,
    ): List<String> =
        device.query("SELECT id FROM book_genres WHERE name = ? AND deletedAt IS NULL", arrayOf(name)).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    private fun olderLocalChange(
        id: String,
        title: String,
        at: Long,
    ) {
        db.openHelper.writableDatabase.execSQL(
            "UPDATE book SET title = ?, updatedAt = ?, dirty = 1 WHERE id = ?",
            arrayOf<Any>(title, at, id),
        )
    }

    private suspend fun localBook(id: String): BookEntity = requireNotNull(dao.getBookEntity(id))

    private fun book(
        id: String,
        title: String = "Dune",
        currentPage: Long? = null,
    ) = BookEntity(
        id = id,
        title = title,
        author = "Frank Herbert",
        status = "reading",
        currentPage = currentPage,
    )

    private fun genre(
        id: String,
        name: String,
    ) = BookGenreEntity(id = id, name = name, isCustom = true)

    private fun session(
        id: String,
        bookId: String,
    ) = ReadingSessionEntity(
        id = id,
        bookId = bookId,
        startedAt = 50,
        startPage = 0,
        updatedAt = 50,
    )

    private fun remoteGenre(
        id: String,
        name: String,
        isCustom: Boolean = true,
    ) = RemoteGenre(
        id = id,
        name = name,
        isCustom = isCustom,
        clientUpdatedAt = 10,
        deletedAt = null,
        updatedAt = remote.nextTimestamp(),
    )

    private fun remoteBook(
        id: String,
        title: String = "Dune",
        genreId: String? = null,
        favorite: Boolean = false,
        clientUpdatedAt: Long = 10,
        deletedAt: String? = null,
        coverObjectPath: String? = null,
    ) = RemoteBook(
        id = id,
        title = title,
        author = "Frank Herbert",
        genreId = genreId,
        status = "reading",
        rating = null,
        startedDate = null,
        finishedDate = null,
        summary = null,
        note = null,
        coverObjectPath = coverObjectPath,
        favorite = favorite,
        totalPages = null,
        currentPage = null,
        clientUpdatedAt = clientUpdatedAt,
        deletedAt = deletedAt,
        updatedAt = remote.nextTimestamp(),
    )

    private fun remoteSession(
        id: String,
        bookId: String,
        endedAt: Long? = null,
    ) = RemoteReadingSession(
        id = id,
        bookId = bookId,
        startedAt = 1,
        endedAt = endedAt,
        startPage = 0,
        endPage = null,
        clientUpdatedAt = 10,
        deletedAt = null,
        updatedAt = remote.nextTimestamp(),
    )

    private companion object {
        const val NOW = 10_000L
        const val MINUTE = 60_000L
    }
}
