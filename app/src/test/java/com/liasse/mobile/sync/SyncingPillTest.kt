package com.liasse.mobile.sync

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncingPillTest {
    private val syncing = MutableStateFlow(false)
    private val hasBooks = MutableStateFlow(false)

    @Test
    fun shortSync_neverShowsThePill() = runTest {
        val shown = collectShown()

        syncing.value = true
        advanceTimeBy(1_500.milliseconds)
        syncing.value = false
        advanceTimeBy(5.seconds)

        assertEquals(listOf(false), shown)
    }

    @Test
    fun longSync_showsThePillAfterTwoSecondsAndHidesItWhenItEnds() = runTest {
        val shown = collectShown()

        syncing.value = true
        advanceTimeBy(1_999.milliseconds)
        assertEquals(listOf(false), shown)

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(listOf(false, true), shown)

        syncing.value = false
        runCurrent()
        assertEquals(listOf(false, true, false), shown)
    }

    @Test
    fun syncsBackToBack_waitAgainBeforeShowingThePill() = runTest {
        val shown = collectShown()

        syncing.value = true
        advanceTimeBy(1.seconds)
        syncing.value = false
        runCurrent()
        syncing.value = true
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(listOf(false), shown)

        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(listOf(false, true), shown)
    }

    @Test
    fun emptyLibrary_showsThePillAsSoonAsTheSyncStarts() = runTest {
        val shown = collectShownForLibrary()

        syncing.value = true
        runCurrent()

        assertEquals(listOf(false, true), shown)
    }

    @Test
    fun emptyLibrary_hidesThePillWhenTheFirstBookArrivesForTheRestOfTheSync() = runTest {
        val shown = collectShownForLibrary()
        syncing.value = true
        runCurrent()

        hasBooks.value = true
        runCurrent()
        advanceTimeBy(5.seconds)
        runCurrent()

        assertEquals(listOf(false, true, false), shown)
    }

    @Test
    fun emptyLibrary_syncEndsWithoutBooks_hidesThePill() = runTest {
        val shown = collectShownForLibrary()
        syncing.value = true
        runCurrent()

        syncing.value = false
        runCurrent()

        assertEquals(listOf(false, true, false), shown)
    }

    @Test
    fun libraryWithBooks_waitsTwoSecondsBeforeShowingThePill() = runTest {
        hasBooks.value = true
        val shown = collectShownForLibrary()

        syncing.value = true
        advanceTimeBy(1_999.milliseconds)
        assertEquals(listOf(false), shown)

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(listOf(false, true), shown)
    }

    private fun TestScope.collectShown(): List<Boolean> {
        val shown = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncing.shownAfter(SYNCING_PILL_DELAY).toList(shown)
        }
        return shown
    }

    private fun TestScope.collectShownForLibrary(): List<Boolean> {
        val shown = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            syncing.shownAfter(SYNCING_PILL_DELAY, libraryHasBooks = hasBooks).toList(shown)
        }
        return shown
    }
}
