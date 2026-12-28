package com.liasse.mobile.model.cover

data class CoverText(
    val title: String,
    val author: String?,
)

data class AiQuota(
    val limit: Int,
    val remaining: Int,
)
