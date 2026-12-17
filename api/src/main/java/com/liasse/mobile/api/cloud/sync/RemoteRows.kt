package com.liasse.mobile.api.cloud.sync

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteGenre(
    val id: String,
    val name: String,
    @SerialName("is_custom") val isCustom: Boolean,
    @SerialName("client_updated_at") val clientUpdatedAt: Long,
    @SerialName("deleted_at") val deletedAt: String?,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RemoteBook(
    val id: String,
    val title: String,
    val author: String,
    @SerialName("genre_id") val genreId: String?,
    val status: String,
    val rating: Float?,
    @SerialName("started_date") val startedDate: Long?,
    @SerialName("finished_date") val finishedDate: Long?,
    val summary: String?,
    val note: String?,
    @SerialName("cover_object_path") val coverObjectPath: String?,
    val favorite: Boolean,
    @SerialName("total_pages") val totalPages: Long?,
    @SerialName("current_page") val currentPage: Long?,
    @SerialName("client_updated_at") val clientUpdatedAt: Long,
    @SerialName("deleted_at") val deletedAt: String?,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RemoteReadingSession(
    val id: String,
    @SerialName("book_id") val bookId: String,
    @SerialName("started_at") val startedAt: Long,
    @SerialName("ended_at") val endedAt: Long?,
    @SerialName("start_page") val startPage: Long,
    @SerialName("end_page") val endPage: Long?,
    @SerialName("client_updated_at") val clientUpdatedAt: Long,
    @SerialName("deleted_at") val deletedAt: String?,
    @SerialName("updated_at") val updatedAt: String? = null,
)
