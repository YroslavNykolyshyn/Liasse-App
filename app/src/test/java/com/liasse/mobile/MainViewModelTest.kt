package com.liasse.mobile

import com.liasse.mobile.core.navigation.Guide
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.model.repository.sync.SyncStatus
import com.liasse.mobile.nav3.Navigation
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val navigation = Navigation()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun firstLaunch_opensGuideOverHome() {
        val settings = AppSettings(isGuideSeen = false)

        val viewModel = viewModel(settings)

        assertEquals(listOf(Home, Guide), navigation.mainBackStack.toList())
        assertEquals(settings, viewModel.settings.value)
    }

    @Test
    fun laterLaunch_startsOnHome() {
        viewModel(AppSettings(isGuideSeen = true))

        assertEquals(listOf(Home), navigation.mainBackStack.toList())
    }

    private fun viewModel(settings: AppSettings) = MainViewModel(
        repository = mockk<ISettingsRepository> { every { this@mockk.settings } returns flowOf(settings) },
        syncController = mockk<ISyncController> { every { status } returns flowOf(SyncStatus()) },
        bookRepository = mockk<IBookRepository> { every { observeHasBooks() } returns flowOf(false) },
        navigation = navigation,
    )
}
