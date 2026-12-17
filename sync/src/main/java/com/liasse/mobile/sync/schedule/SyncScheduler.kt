package com.liasse.mobile.sync.schedule

interface SyncScheduler {
    fun requestSync()

    fun syncNow()

    fun schedulePeriodic()

    fun cancelAll()
}
