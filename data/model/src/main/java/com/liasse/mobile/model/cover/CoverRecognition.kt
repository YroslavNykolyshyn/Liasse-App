package com.liasse.mobile.model.cover

sealed interface CoverRecognition {
    data class Recognized(
        val cover: CoverText,
        val quota: AiQuota,
    ) : CoverRecognition

    data class Unreadable(
        val quota: AiQuota,
    ) : CoverRecognition

    data object LimitReached : CoverRecognition

    data object Failed : CoverRecognition
}
