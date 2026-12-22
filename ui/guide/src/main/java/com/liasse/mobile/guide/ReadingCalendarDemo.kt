package com.liasse.mobile.guide

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.stats.StatsUiMapper
import com.liasse.mobile.stats.components.ReadingCalendar
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
internal fun ReadingCalendarDemo() {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val firstDayOfWeek = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val bookTitle = stringResource(R.string.guide_sample_book_title)
    val bookAuthor = stringResource(R.string.guide_sample_book_author)
    val sample = remember(bookTitle, bookAuthor) { SampleReading(today, zone, bookTitle, bookAuthor) }

    var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    val stats = remember(sample, month) { sample.month(month) }
    val calendar = remember(stats, selectedDate) {
        StatsUiMapper.calendar(stats, selectedDate, today, firstDayOfWeek)
    }
    val selectedDay = remember(stats, selectedDate) {
        selectedDate?.let { date ->
            StatsUiMapper.dayDetails(date, stats.days[date], zone, System.currentTimeMillis())
        }
    }

    fun showMonth(newMonth: YearMonth) {
        month = newMonth
        selectedDate = null
    }

    ReadingCalendar(
        calendar = calendar,
        selectedDay = selectedDay,
        onPreviousMonth = { showMonth(month.minusMonths(1)) },
        onNextMonth = { showMonth(month.plusMonths(1)) },
        onDayClick = { date -> selectedDate = date.takeIf { it != selectedDate } },
        onDayDetailsCollapse = { selectedDate = null },
    )
}
