package com.liasse.mobile.guide

import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.Guide
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class GuideViewModelTest {
    private val navigation = mockk<INavigation>(relaxed = true) {
        every { mainBackStack } returns listOf(Home, Guide)
    }
    private val settingsRepository = mockk<ISettingsRepository>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun opening_marksGuideAsSeen() {
        viewModel()

        coVerify(exactly = 1) { settingsRepository.setGuideSeen() }
    }

    @Test
    fun failedSave_keepsGuideUsable() {
        coEvery { settingsRepository.setGuideSeen() } throws IOException()

        viewModel().onAction(GuideUIAction.OnClose)

        verify { navigation.goBack() }
    }

    @Test
    fun openDestination_keepsGuideInBackStack() {
        viewModel().onAction(GuideUIAction.OnOpenDestination(AddBookInProgress))

        verify { navigation.goTo(AddBookInProgress) }
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun openPreferences_whenGuideWasOpenedFromThere_goesBack() {
        every { navigation.mainBackStack } returns listOf(Home, Preferences, Guide)

        viewModel().onAction(GuideUIAction.OnOpenDestination(Preferences))

        verify { navigation.goBack() }
        verify(exactly = 0) { navigation.goTo(any()) }
    }

    private fun viewModel() = GuideViewModel(navigation, settingsRepository, mockk(relaxed = true))
}
