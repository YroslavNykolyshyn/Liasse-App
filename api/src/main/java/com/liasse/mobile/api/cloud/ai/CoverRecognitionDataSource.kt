package com.liasse.mobile.api.cloud.ai

interface CoverRecognitionDataSource {
    suspend fun recognize(jpeg: ByteArray): RemoteCoverText

    suspend fun quota(): RemoteAiQuota
}
