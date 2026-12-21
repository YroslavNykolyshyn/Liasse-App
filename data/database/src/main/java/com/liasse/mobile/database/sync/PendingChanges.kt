package com.liasse.mobile.database.sync

data class PendingChanges(
    val count: Int,
    val latestChange: Long?,
)
