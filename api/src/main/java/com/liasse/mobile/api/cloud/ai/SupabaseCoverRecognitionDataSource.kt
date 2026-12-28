package com.liasse.mobile.api.cloud.ai

import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import java.util.Base64
import javax.inject.Inject

class SupabaseCoverRecognitionDataSource @Inject constructor(
    private val client: Lazy<SupabaseClient>,
) : CoverRecognitionDataSource {
    override suspend fun recognize(jpeg: ByteArray): RemoteCoverText = try {
        client.get().functions.invoke(FUNCTION) {
            contentType(ContentType.Application.Json)
            setBody(CoverPhoto(Base64.getEncoder().encodeToString(jpeg)))
            timeout {
                requestTimeoutMillis = RECOGNITION_TIMEOUT_MILLIS
                socketTimeoutMillis = RECOGNITION_TIMEOUT_MILLIS
            }
        }.body()
    } catch (e: RestException) {
        throw if (e.statusCode == TOO_MANY_REQUESTS) AiLimitReachedException(e) else e
    }

    override suspend fun quota(): RemoteAiQuota = client.get().functions.invoke(FUNCTION) {
        method = HttpMethod.Get
    }.body()

    @Serializable
    private data class CoverPhoto(
        val image: String,
    )

    private companion object {
        const val FUNCTION = "recognize-cover"
        const val TOO_MANY_REQUESTS = 429
        const val RECOGNITION_TIMEOUT_MILLIS = 30_000L
    }
}
