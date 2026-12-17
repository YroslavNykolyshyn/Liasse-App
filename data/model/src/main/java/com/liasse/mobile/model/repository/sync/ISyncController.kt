package com.liasse.mobile.model.repository.sync

import kotlinx.coroutines.flow.Flow

data class SyncStatus(
    val lastSyncedAt: Long? = null,
    val isSyncing: Boolean = false,
    val otherAccountData: Boolean = false,
)

interface ISyncController {
    val status: Flow<SyncStatus>

    fun syncNow()

    suspend fun syncBeforeSignOut(): Int

    suspend fun clearLocalData()

    suspend fun replaceLocalData()
}
