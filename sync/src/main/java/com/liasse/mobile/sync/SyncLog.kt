package com.liasse.mobile.sync

import com.liasse.mobile.sharedapp.logger.ILogger
import javax.inject.Inject
import javax.inject.Singleton

internal enum class SyncFlow(
    val label: String,
) {
    Trigger("SYNC Trigger"),
    Worker("SYNC Worker"),
    Upload("SYNC Upload"),
    Refresh("SYNC Refresh"),
}

@Singleton
class SyncLogger @Inject constructor(
    private val logger: ILogger,
) {
    internal fun start(
        flow: SyncFlow,
        subject: String,
    ) {
        logger.i(TAG, "[${flow.label}] START $subject")
    }

    internal fun end(
        flow: SyncFlow,
        subject: String,
    ) {
        logger.i(TAG, "[${flow.label}] END $subject")
    }

    internal fun info(
        flow: SyncFlow,
        message: String,
    ) {
        logger.i(TAG, "[${flow.label}] $message")
    }

    internal fun item(
        flow: SyncFlow,
        message: String,
    ) {
        logger.d(TAG, "[${flow.label}] $message")
    }

    internal fun warn(
        flow: SyncFlow,
        message: String,
        error: Throwable? = null,
    ) {
        logger.w(TAG, "[${flow.label}] $message", error)
    }

    private companion object {
        const val TAG = "Sync"
    }
}
