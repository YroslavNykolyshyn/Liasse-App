package com.liasse.mobile.sync

import androidx.room.Room
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.sync.SyncMetaEntity
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.sharedapp.lifecycle.IAppLifecycle
import com.liasse.mobile.sharedapp.logger.LogcatLogger
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import com.liasse.mobile.sync.schedule.SyncCoordinator
import com.liasse.mobile.sync.schedule.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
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
class SyncCoordinatorTest {
    private lateinit var db: BookDatabase
    private lateinit var scope: CoroutineScope
    private val authState = MutableStateFlow<AuthState>(AuthState.Loading)
    private val scheduler = RecordingScheduler()
    private val online = MutableStateFlow(true)
    private val foreground = MutableStateFlow(true)
    private val now = 1_000_000_000L
    private lateinit var coordinator: SyncCoordinator

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        coordinator = SyncCoordinator(
            auth = FakeAuth(authState),
            syncDao = db.syncDao(),
            network = FakeNetwork(online),
            appLifecycle = FakeLifecycle(foreground),
            clock = Clock.fixed(Instant.ofEpochMilli(now), ZoneOffset.UTC),
            scheduler = scheduler,
            log = SyncLogger(LogcatLogger()),
        ).apply {
            changeDebounceMillis = DEBOUNCE
        }
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    @Test
    fun signedOutAtStart_cancelsPendingWorkAndDoesNotSync() = runBlocking {
        authState.value = AuthState.SignedOut
        coordinator.start(scope)

        eventually { assertEquals(listOf("cancelAll"), scheduler.calls) }
    }

    @Test
    fun loadingState_isIgnored() = runBlocking {
        coordinator.start(scope)
        delay(SETTLE)

        assertEquals(emptyList<String>(), scheduler.calls)
    }

    @Test
    fun signIn_schedulesPeriodicWorkAndSyncsRightAway() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")

        eventually { assertEquals(listOf("schedulePeriodic", "syncNow"), scheduler.calls) }
    }

    @Test
    fun signOut_cancelsAllWork() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        authState.value = AuthState.SignedOut

        eventually { assertEquals("cancelAll", scheduler.calls.last()) }
    }

    @Test
    fun manyLocalChanges_requestOneSyncAfterTheyStop() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        repeat(5) { page ->
            db.bookDao().saveBook(
                BookEntity(id = "b1", title = "Dune", author = "FH", status = "reading", currentPage = page.toLong()),
                now = page.toLong(),
            )
            delay(DEBOUNCE / 4)
        }

        eventually { assertEquals(1, scheduler.calls.count { it == "requestSync" }) }
        delay(SETTLE)
        assertEquals(1, scheduler.calls.count { it == "requestSync" })
    }

    @Test
    fun rejectedChange_doesNotRequestMoreSyncs() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }
        saveBook("b1")
        eventually { assertEquals(1, scheduler.calls.count { it == "requestSync" }) }

        db.syncDao().markBookRejected("b1", updatedAt = 1, attempts = 1, error = "23514", nextSyncAt = now + MINUTE)
        db.syncDao().putMeta(SyncMetaEntity("last_synced_at", now.toString()))
        db.syncDao().upsertBook(BookEntity(id = "b2", title = "Emma", author = "JA", status = "none", dirty = false))
        delay(SETTLE)

        assertEquals(1, scheduler.calls.count { it == "requestSync" })
    }

    @Test
    fun rejectedChangeEditedAgain_requestsASync() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }
        saveBook("b1")
        eventually { assertEquals(1, scheduler.calls.count { it == "requestSync" }) }
        db.syncDao().markBookRejected("b1", updatedAt = 1, attempts = 1, error = "23514", nextSyncAt = now + MINUTE)
        delay(SETTLE)

        db.bookDao().saveBook(BookEntity(id = "b1", title = "Fixed", author = "FH", status = "reading"), now = 2)

        eventually { assertEquals(2, scheduler.calls.count { it == "requestSync" }) }
    }

    @Test
    fun pendingRowEditedAgain_requestsAnotherSync() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }
        saveBook("b1")
        eventually { assertEquals(1, scheduler.calls.count { it == "requestSync" }) }
        delay(SETTLE)

        db.bookDao().saveBook(BookEntity(id = "b1", title = "Dune Messiah", author = "FH", status = "reading"), now = 2)

        eventually { assertEquals(2, scheduler.calls.count { it == "requestSync" }) }
    }

    @Test
    fun changesWhileOffline_waitUntilTheDeviceIsOnline() = runBlocking {
        online.value = false
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        saveBook("b1")
        delay(SETTLE)
        assertEquals(0, scheduler.calls.count { it == "requestSync" })

        online.value = true

        eventually {
            assertEquals(1, scheduler.calls.count { it == "requestSync" })
            assertEquals(2, scheduler.calls.count { it == "syncNow" })
        }
    }

    @Test
    fun comingBackOnline_withNothingPending_refreshesOnce() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        online.value = false
        delay(DEBOUNCE / 4)
        online.value = true

        eventually { assertEquals(2, scheduler.calls.count { it == "syncNow" }) }
        delay(SETTLE)
        assertEquals(0, scheduler.calls.count { it == "requestSync" })
    }

    @Test
    fun signingInOnline_syncsOnlyOnce() = runBlocking {
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")

        eventually { assertEquals(2, scheduler.calls.size) }
        delay(SETTLE)
        assertEquals(1, scheduler.calls.count { it == "syncNow" })
    }

    @Test
    fun appReturningAfterAWhile_refreshes() = runBlocking {
        db.syncDao().putMeta(SyncMetaEntity("last_synced_at", (now - 10 * MINUTE).toString()))
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        foreground.value = false
        delay(DEBOUNCE / 4)
        foreground.value = true

        eventually { assertEquals(2, scheduler.calls.count { it == "syncNow" }) }
    }

    @Test
    fun appReturningSoonAfterASync_doesNotRefresh() = runBlocking {
        db.syncDao().putMeta(SyncMetaEntity("last_synced_at", (now - MINUTE).toString()))
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        foreground.value = false
        delay(DEBOUNCE / 4)
        foreground.value = true
        delay(SETTLE)

        assertEquals(1, scheduler.calls.count { it == "syncNow" })
    }

    @Test
    fun appReturningWhileOffline_doesNotRefresh() = runBlocking {
        db.syncDao().putMeta(SyncMetaEntity("last_synced_at", (now - 10 * MINUTE).toString()))
        coordinator.start(scope)
        authState.value = AuthState.SignedIn("a@b.c")
        eventually { assertEquals(2, scheduler.calls.size) }

        online.value = false
        foreground.value = false
        delay(DEBOUNCE / 4)
        foreground.value = true
        delay(SETTLE)

        assertEquals(1, scheduler.calls.count { it == "syncNow" })
    }

    @Test
    fun changesWhileSignedOut_requestNothing() = runBlocking {
        authState.value = AuthState.SignedOut
        coordinator.start(scope)
        eventually { assertEquals(listOf("cancelAll"), scheduler.calls) }

        db.bookDao().saveBook(BookEntity(id = "b1", title = "Dune", author = "FH", status = "reading"), now = 1)
        delay(SETTLE)

        assertEquals(listOf("cancelAll"), scheduler.calls)
    }

    private suspend fun saveBook(id: String) = db.bookDao().saveBook(
        BookEntity(id = id, title = "Dune", author = "FH", status = "reading"),
        now = 1,
    )

    private suspend fun eventually(check: () -> Unit) {
        var last: Throwable? = null
        try {
            withTimeout(TIMEOUT) {
                while (true) {
                    try {
                        check()
                        return@withTimeout
                    } catch (e: AssertionError) {
                        last = e
                    }
                    delay(20)
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            throw last ?: e
        }
    }

    private class RecordingScheduler : SyncScheduler {
        private val recorded = mutableListOf<String>()
        val calls: List<String> get() = synchronized(recorded) { recorded.toList() }

        private fun record(call: String) = synchronized(recorded) { recorded += call }

        override fun requestSync() = record("requestSync")

        override fun syncNow() = record("syncNow")

        override fun schedulePeriodic() = record("schedulePeriodic")

        override fun cancelAll() = record("cancelAll")
    }

    private class FakeLifecycle(
        private val state: MutableStateFlow<Boolean>,
    ) : IAppLifecycle {
        override val isForegroundFlow: Flow<Boolean> = state
    }

    private class FakeNetwork(
        private val state: MutableStateFlow<Boolean>,
    ) : INetworkMonitor {
        override val isOnlineFlow: Flow<Boolean> = state

        override suspend fun isOnline() = state.value
    }

    private class FakeAuth(
        override val authState: MutableStateFlow<AuthState>,
    ) : IAuthRepository {
        override val googleWebClientId: String? = null

        override suspend fun signInWithGoogle(
            googleIdToken: String,
            rawNonce: String,
        ) = Unit

        override suspend fun signOut() = Unit

        override suspend fun deleteAccount() = Unit
    }

    private companion object {
        const val MINUTE = 60_000L
        const val DEBOUNCE = 200L
        const val SETTLE = 700L
        const val TIMEOUT = 5_000L
    }
}
