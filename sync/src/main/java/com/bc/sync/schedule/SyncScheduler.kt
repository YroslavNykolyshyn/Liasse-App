package com.bc.sync.schedule

interface SyncScheduler {
    fun requestSync()

    fun syncNow()

    fun schedulePeriodic()

    fun cancelAll()
}
