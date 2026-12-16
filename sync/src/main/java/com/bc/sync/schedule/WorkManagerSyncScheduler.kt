package com.bc.sync.schedule

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : SyncScheduler {

    private val workManager get() = WorkManager.getInstance(context)

    private val needsNetwork = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun requestSync() {
        workManager.enqueueUniqueWork(
            CHANGES_WORK,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            oneTimeRequest(),
        )
    }

    override fun syncNow() {
        workManager.enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.KEEP, oneTimeRequest())
    }

    override fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(PERIOD_HOURS, TimeUnit.HOURS)
            .setConstraints(needsNetwork)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun cancelAll() {
        listOf(CHANGES_WORK, NOW_WORK, PERIODIC_WORK).forEach(workManager::cancelUniqueWork)
    }

    private fun oneTimeRequest() = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(needsNetwork)
        .build()

    private companion object {
        const val CHANGES_WORK = "sync-changes"
        const val NOW_WORK = "sync-now"
        const val PERIODIC_WORK = "sync-periodic"
        const val PERIOD_HOURS = 12L
    }
}
