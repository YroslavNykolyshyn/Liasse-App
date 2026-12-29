package com.liasse.mobile

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.stats.AchievementTracker
import com.liasse.mobile.session.ReadingSessionNotificationController
import com.liasse.mobile.sync.schedule.SyncCoordinator
import com.liasse.mobile.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class LiasseApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var bookRepository: IBookRepository

    @Inject
    @ApplicationScope
    lateinit var appScope: CoroutineScope

    @Inject
    lateinit var sessionNotifications: ReadingSessionNotificationController

    @Inject
    lateinit var achievementTracker: AchievementTracker

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var syncCoordinator: SyncCoordinator

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        sessionNotifications.start()
        achievementTracker.start()
        syncCoordinator.start(appScope)
        widgetUpdater.start()

        appScope.launch {
            runCatching { bookRepository.seedPredefinedGenres() }
                .onFailure { Log.e("LiasseApp", "Genre seeding failed", it) }
        }
    }
}
