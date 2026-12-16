package com.liasse.mobile.sync.schedule

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.liasse.mobile.sync.SyncEngine
import com.liasse.mobile.sync.SyncFlow
import com.liasse.mobile.sync.SyncLogger
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.coroutines.cancellation.CancellationException

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val engine: SyncEngine,
    private val log: SyncLogger,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val request = "reason=${inputData.getString(KEY_REASON) ?: "unknown"} attempt=${runAttemptCount + 1}"
        log.start(SyncFlow.Worker, request)
        return try {
            val result = engine.sync()
            log.end(SyncFlow.Worker, "$request result=$result")
            Result.success()
        } catch (e: CancellationException) {
            log.warn(SyncFlow.Worker, "CANCELLED $request")
            throw e
        } catch (e: Exception) {
            val retry = runAttemptCount + 1 < MAX_ATTEMPTS
            log.warn(SyncFlow.Worker, "FAILED $request, ${if (retry) "will retry" else "giving up"}", e)
            if (retry) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_REASON = "reason"
        private const val MAX_ATTEMPTS = 5
    }
}
