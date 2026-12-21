package com.liasse.mobile.model.repository.session

import androidx.room.withTransaction
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.session.ReadingSessionDao
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.toDomain
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ReadingSessionRepository @Inject constructor(
    private val db: BookDatabase,
    private val sessionDao: ReadingSessionDao,
    private val bookDao: BookDao,
    private val coverStorage: BookCoverStorage,
    private val clock: Clock,
) : IReadingSessionRepository {
    override val activeSession =
        sessionDao.observeActive().map { it?.toDomain(coverStorage::absolutePath) }.distinctUntilChanged()

    override suspend fun setPage(page: Long) {
        val s = sessionDao.getActive() ?: return
        bookDao.setCurrentPageClamped(s.bookId, page, clock.millis())
    }

    override suspend fun start(bookId: String) = db.withTransaction {
        val book = bookDao.getBookById(bookId)?.book ?: return@withTransaction
        require(book.status == ReadingStatus.READING.value)
        val now = clock.millis()
        sessionDao.finishActive(now)
        sessionDao.insert(
            ReadingSessionEntity(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                startedAt = now,
                startPage = book.currentPage ?: 0,
                updatedAt = now,
                dirty = true,
            ),
        )
    }

    override suspend fun changePage(delta: Long) {
        val s = sessionDao.getActive() ?: return
        bookDao.changeCurrentPage(s.bookId, delta, clock.millis())
    }

    override suspend fun finish(): ReadingSessionSummary? = db.withTransaction {
        val session = sessionDao.getActive() ?: return@withTransaction null
        val book = bookDao.getBookById(session.bookId)?.book
        val now = clock.millis()

        sessionDao.finishActive(now)

        val endPage = book?.currentPage ?: session.startPage
        ReadingSessionSummary(
            bookId = session.bookId,
            bookTitle = book?.title.orEmpty(),
            startPage = session.startPage,
            endPage = endPage,
            startedAt = session.startedAt,
            endedAt = now,
        )
    }
}
