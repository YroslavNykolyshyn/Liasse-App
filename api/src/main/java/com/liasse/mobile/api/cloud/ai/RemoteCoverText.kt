package com.liasse.mobile.api.cloud.ai

import kotlinx.serialization.Serializable

@Serializable
data class RemoteCoverText(
    val title: String? = null,
    val author: String? = null,
    val limit: Int,
    val remaining: Int,
)

@Serializable
data class RemoteAiQuota(
    val limit: Int,
    val remaining: Int,
)
