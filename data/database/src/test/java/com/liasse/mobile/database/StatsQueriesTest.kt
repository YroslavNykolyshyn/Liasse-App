package com.liasse.mobile.database

import androidx.room.Room
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.database.stats.AchievementEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StatsQueriesTest {
    private lateinit var db: BookDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun historyBetween_respectsBoundsAndTombstones() = runBlocking {
        db.bookDao().saveBook(book("b1", currentPage = 40), now = 1)
        val sessions = db.readingSessionDao()
        sessions.insert(session("before", startedAt = 99, endedAt = 120, endPage = 10))
        sessions.insert(session("first", startedAt = 100, endedAt = 150, endPage = 20))
        sessions.insert(session("deleted", startedAt = 120, endedAt = 130, endPage = 20, deletedAt = 140))
        sessions.insert(session("last", startedAt = 199, endedAt = 210, endPage = 30))
        sessions.insert(session("after", startedAt = 200, endedAt = 220, endPage = 30))

        val rows = sessions.observeHistoryBetween(from = 100, to = 200).first()

        assertEquals(listOf("first", "last"), rows.map { it.id })
        assertEquals("Dune", rows.first().bookTitle)
    }

    @Test
    fun historyBetween_activeSessionUsesLiveCurrentPage() = runBlocking {
        db.bookDao().saveBook(book("b1", currentPage = 40), now = 1)
        db.readingSessionDao().insert(session("live", startedAt = 100, endedAt = null, endPage = null))

        val row = db.readingSessionDao().observeHistoryBetween(0, 1_000).first().single()
        assertEquals(40L, row.endPage)
        assertNull(row.endedAt)

        db.bookDao().setCurrentPageClamped("b1", page = 55, now = 2)
        assertEquals(55L, db.readingSessionDao().observeHistoryBetween(0, 1_000).first().single().endPage)
    }

    @Test
    fun finishedBetween_countsOnlyFinishedLiveBooksInRange() = runBlocking {
        val dao = db.bookDao()
        dao.saveBook(book("in", status = "already_read", finishedDate = 150), now = 1)
        dao.saveBook(book("edge", status = "already_read", finishedDate = 200), now = 1)
        dao.saveBook(book("reading", status = "reading", finishedDate = 150), now = 1)
        dao.saveBook(book("noDate", status = "already_read", finishedDate = null), now = 1)
        dao.saveBook(book("deleted", status = "already_read", finishedDate = 160), now = 1)
        dao.deleteBook("deleted", now = 2)

        val rows = dao.observeFinishedBetween("already_read", from = 100, to = 200).first()

        assertEquals(listOf("in"), rows.map { it.id })
    }

    @Test
    fun effectiveGoal_carriesForwardLatestEarlierGoal() = runBlocking {
        val goals = db.readingGoalDao()
        goals.setTarget("month", "2026-08", "books_finished", target = 2, now = 10)
        goals.setTarget("month", "2026-10", "books_finished", target = 4, now = 20)
        goals.setTarget("year", "2026", "books_finished", target = 12, now = 30)

        assertNull(goals.observeEffective("month", "2026-07").first())
        assertEquals(2, goals.observeEffective("month", "2026-09").first()?.target)
        assertEquals(4, goals.observeEffective("month", "2026-12").first()?.target)
        assertEquals(12, goals.observeEffective("year", "2027").first()?.target)
    }

    @Test
    fun setTarget_keepsCreatedAtOnUpdate() = runBlocking {
        val goals = db.readingGoalDao()
        goals.setTarget("year", "2026", "books_finished", target = 10, now = 10)
        goals.setTarget("year", "2026", "books_finished", target = 15, now = 20)

        val goal = requireNotNull(goals.get("year", "2026"))
        assertEquals(15, goal.target)
        assertEquals(10L, goal.createdAt)
        assertEquals(20L, goal.updatedAt)
    }

    @Test
    fun insertAchievement_ignoresDuplicates() = runBlocking {
        val dao = db.achievementDao()
        val first = achievement(unlockedAt = 100)

        assertTrue(dao.insert(first) > 0)
        assertEquals(-1L, dao.insert(first.copy(unlockedAt = 999)))

        val all = dao.observeAll().first()
        assertEquals(1, all.size)
        assertEquals(100L, all.single().unlockedAt)
    }

    private fun book(
        id: String,
        status: String = "reading",
        currentPage: Long? = null,
        finishedDate: Long? = null,
    ) = BookEntity(
        id = id,
        title = "Dune",
        author = "Frank Herbert",
        status = status,
        currentPage = currentPage,
        finishedDate = finishedDate,
    )

    private fun session(
        id: String,
        startedAt: Long,
        endedAt: Long?,
        endPage: Long?,
        deletedAt: Long? = null,
    ) = ReadingSessionEntity(
        id = id,
        bookId = "b1",
        startedAt = startedAt,
        endedAt = endedAt,
        startPage = 0,
        endPage = endPage,
        deletedAt = deletedAt,
    )

    private fun achievement(unlockedAt: Long) = AchievementEntity(
        id = "monthly_goal:2026-10",
        type = "monthly_goal",
        periodKey = "2026-10",
        metric = "books_finished",
        target = 3,
        unlockedAt = unlockedAt,
    )
}
