package com.bc.sync

import androidx.room.Room
import com.bc.database.BookDatabase
import com.bc.database.BookEntity
import com.bc.model.repository.auth.AuthState
import com.bc.model.repository.auth.IAuthRepository
import com.bc.sync.schedule.SyncCoordinator
import com.bc.sync.schedule.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SyncCoordinatorTest {

    private lateinit var db: BookDatabase
    private lateinit var scope: CoroutineScope
    private val authState = MutableStateFlow<AuthState>(AuthState.Loading)
    private val scheduler = RecordingScheduler()
    private lateinit var coordinator: SyncCoordinator

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        coordinator = SyncCoordinator(FakeAuth(authState), db.syncDao(), scheduler).apply {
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
            db.bookDao().saveBook(BookEntity(id = "b1", title = "Dune", author = "FH", status = "reading", currentPage = page.toLong()), now = page.toLong())
            delay(DEBOUNCE / 4)
        }

        eventually { assertEquals(1, scheduler.calls.count { it == "requestSync" }) }
        delay(SETTLE)
        assertEquals(1, scheduler.calls.count { it == "requestSync" })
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

    private suspend fun eventually(check: () -> Unit) {
        var last: Throwable? = null
        try {
            withTimeout(TIMEOUT) {
                while (true) {
                    try { check(); return@withTimeout } catch (e: AssertionError) { last = e }
                    delay(20)
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            throw last ?: e
        }
    }

    private class RecordingScheduler : SyncScheduler {
        val calls = java.util.Collections.synchronizedList(mutableListOf<String>())
        override fun requestSync() { calls += "requestSync" }
        override fun syncNow() { calls += "syncNow" }
        override fun schedulePeriodic() { calls += "schedulePeriodic" }
        override fun cancelAll() { calls += "cancelAll" }
    }

    private class FakeAuth(override val authState: MutableStateFlow<AuthState>) : IAuthRepository {
        override val googleWebClientId: String? = null
        override suspend fun signInWithGoogle(googleIdToken: String, rawNonce: String) = Unit
        override suspend fun signOut() = Unit
        override suspend fun deleteAccount() = Unit
    }

    private companion object {
        const val DEBOUNCE = 200L
        const val SETTLE = 700L
        const val TIMEOUT = 5_000L
    }
}
