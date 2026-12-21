package com.liasse.mobile.nav3

import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.Home
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {
    private object Library : NavKey

    private object Details : NavKey

    @Test
    fun locked_ignoresEveryMove() {
        val navigation = Navigation()
        navigation.goTo(Library)
        navigation.setLocked(true)

        navigation.switchTab(Home)
        navigation.goTo(Details)
        navigation.replace(Details)
        navigation.goBack()

        assertEquals(listOf(Home, Library), navigation.mainBackStack.toList())
    }

    @Test
    fun unlocked_movesAgain() {
        val navigation = Navigation()
        navigation.goTo(Library)
        navigation.setLocked(true)
        navigation.setLocked(false)

        navigation.switchTab(Home)

        assertEquals(listOf(Home), navigation.mainBackStack.toList())
    }
}
