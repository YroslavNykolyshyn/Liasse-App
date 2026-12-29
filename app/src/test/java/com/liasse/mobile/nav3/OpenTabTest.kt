package com.liasse.mobile.nav3

import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.core.navigation.Stats
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenTabTest {
    private val navigation = Navigation()

    @Test
    fun `opens the tab from another tab`() {
        navigation.switchTab(Library)

        navigation.openTab(Stats)

        assertEquals(listOf(Home, Stats), navigation.mainBackStack.toList())
    }

    @Test
    fun `keeps an open form`() {
        navigation.goTo(AddBookToRead)

        navigation.openTab(Stats)

        assertEquals(listOf(Home, AddBookToRead), navigation.mainBackStack.toList())
    }
}
