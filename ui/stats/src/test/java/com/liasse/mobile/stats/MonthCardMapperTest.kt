package com.liasse.mobile.stats

import com.liasse.mobile.model.stats.FinishedBook
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MonthCardMapperTest {
    private val october = YearMonth.of(2026, 10)
    private val today = LocalDate.of(2026, 10, 19)

    @Test
    fun noFinishedBooks_usesCalendarWithReadingDaysAndPages() {
        val card = card(books = emptyList(), pagesByDay = mapOf(5 to 20L, 6 to 15L))

        assertEquals(MonthCardStyle.CALENDAR, card.style)
        assertEquals(2, card.readingDays)
        assertEquals(35L, card.pagesRead)
        assertEquals(
            listOf(5, 6),
            card.cells.filterIsInstance<CalendarCellUi.Day>().filter { it.hasReading }.map { it.date.dayOfMonth },
        )
    }

    @Test
    fun finishedBook_usesShelfEvenWithoutSessions() {
        val card = card(books = listOf(book("a", 300)))

        assertEquals(MonthCardStyle.SHELF, card.style)
        assertEquals(0, card.readingDays)
        assertEquals(listOf("a"), card.spines.map { it.title })
        assertEquals(0, card.booksNotShown)
    }

    @Test
    fun spineWidth_growsWithPagesAndStaysInBounds() {
        val card = card(books = listOf(book("short", 10), book("medium", 300), book("long", 5_000)))
        val (short, medium, long) = card.spines.map { it.width }

        assertEquals(44, short)
        assertTrue(medium in (short + 1)..<long)
        assertEquals(136, long)
    }

    @Test
    fun unknownPageCount_usesDefaultSpineWidth() {
        val card = card(books = listOf(book("none", null), book("zero", 0)))

        assertEquals(listOf(64, 64), card.spines.map { it.width })
    }

    @Test
    fun manyBooks_showsSevenThatFitTheShelfAndCountsTheRest() {
        val card = card(books = List(10) { book("b$it", 5_000) })
        val shelf = card.spines.sumOf { it.width } + MonthCardMapper.SPINE_GAP * (card.spines.size - 1)

        assertEquals(10, card.booksFinished)
        assertEquals(7, card.spines.size)
        assertEquals(3, card.booksNotShown)
        assertTrue(shelf <= MonthCardMapper.SHELF_WIDTH)
    }

    private fun card(
        books: List<FinishedBook>,
        pagesByDay: Map<Int, Long> = emptyMap(),
    ): MonthCardUi {
        val days = pagesByDay.entries.associate { (day, pages) ->
            val date = october.atDay(day)
            date to ReadingDay(date, emptyList(), emptyList(), 0, pages)
        }
        return MonthCardMapper.map(MonthReadingStats(october, days), books, today, DayOfWeek.MONDAY)
    }

    private fun book(
        id: String,
        pages: Long?,
    ) = FinishedBook(id = id, title = id, finishedDate = 1, totalPages = pages)
}
