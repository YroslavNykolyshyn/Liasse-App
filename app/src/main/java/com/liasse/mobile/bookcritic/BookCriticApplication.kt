package com.liasse.mobile.bookcritic

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.liasse.mobile.bookcritic.session.ReadingSessionNotificationController
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.sync.schedule.SyncCoordinator
import dagger.hilt.android.HiltAndroidApp
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class BookCriticApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var bookRepository: IBookRepository

    @Inject
    @ApplicationScope
    lateinit var appScope: CoroutineScope

    @Inject
    lateinit var sessionNotifications: ReadingSessionNotificationController

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var syncCoordinator: SyncCoordinator

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        sessionNotifications.start()
        syncCoordinator.start(appScope)

        appScope.launch {
            runCatching { bookRepository.seedPredefinedGenres() }
                .onFailure { Log.e("BookCriticApp", "Genre seeding failed", it) }
        }
    }
}