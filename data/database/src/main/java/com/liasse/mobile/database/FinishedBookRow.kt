package com.liasse.mobile.database

data class FinishedBookRow(
    val id: String,
    val title: String,
    val finishedDate: Long,
    val totalPages: Long?,
)
