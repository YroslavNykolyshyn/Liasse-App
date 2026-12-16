package com.bc.sync

import android.util.Log

internal enum class SyncFlow(val label: String) {
    Trigger("SYNC Trigger"),
    Worker("SYNC Worker"),
    Upload("SYNC Upload"),
    Refresh("SYNC Refresh"),
}

internal object SyncLog {
    private const val TAG = "Sync"

    fun start(flow: SyncFlow, subject: String) {
        Log.i(TAG, "[${flow.label}] START $subject")
    }

    fun end(flow: SyncFlow, subject: String) {
        Log.i(TAG, "[${flow.label}] END $subject")
    }

    fun info(flow: SyncFlow, message: String) {
        Log.i(TAG, "[${flow.label}] $message")
    }

    fun item(flow: SyncFlow, message: String) {
        Log.d(TAG, "[${flow.label}] $message")
    }

    fun warn(flow: SyncFlow, message: String, error: Throwable? = null) {
        Log.w(TAG, "[${flow.label}] $message", error)
    }
}
