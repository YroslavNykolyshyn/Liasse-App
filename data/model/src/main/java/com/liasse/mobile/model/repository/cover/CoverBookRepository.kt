package com.liasse.mobile.model.repository.cover

import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.api.cloud.ai.AiLimitReachedException
import com.liasse.mobile.api.cloud.ai.CoverRecognitionDataSource
import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.model.cover.CoverBookMatcher
import com.liasse.mobile.model.cover.CoverRecognition
import com.liasse.mobile.model.cover.CoverText
import com.liasse.mobile.model.image.CoverEncoder
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.isbn.toIsbnBook
import com.liasse.mobile.sharedapp.logger.ILogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class CoverBookRepository @Inject constructor(
    private val recognition: CoverRecognitionDataSource,
    private val coverEncoder: CoverEncoder,
    private val googleBooksApi: GoogleBooksApi,
    private val googleBooksConfig: GoogleBooksConfig,
    private val logger: ILogger,
) : ICoverBookRepository {
    override suspend fun getQuota(): AiQuota? = try {
        recognition.quota().let { AiQuota(limit = it.limit, remaining = it.remaining) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.w(TAG, "Cover scan quota is unavailable", e)
        null
    }

    override suspend fun recognizeCover(photo: File): CoverRecognition {
        logger.i(TAG, "START cover recognition")
        return try {
            val answer = recognition.recognize(compress(photo))
            val quota = AiQuota(limit = answer.limit, remaining = answer.remaining)
            val title = answer.title?.trim().orEmpty()
            logger.i(TAG, "END cover recognition: title found ${title.isNotEmpty()}")
            if (title.isEmpty()) {
                CoverRecognition.Unreadable(quota)
            } else {
                CoverRecognition.Recognized(CoverText(title, answer.author?.trim()?.ifEmpty { null }), quota)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiLimitReachedException) {
            logger.w(TAG, "END cover recognition: monthly limit reached", e)
            CoverRecognition.LimitReached
        } catch (e: Exception) {
            logger.e(TAG, "END cover recognition: failed", e)
            CoverRecognition.Failed
        }
    }

    override suspend fun findEditions(cover: CoverText): Result<List<IsbnBook>> {
        logger.i(TAG, "START edition search")
        return try {
            val books = searchQueries(cover).firstNotNullOfOrNull { query ->
                CoverBookMatcher.match(cover, search(query)).ifEmpty { null }
            }.orEmpty()
            logger.i(TAG, "END edition search: ${books.size} results")
            Result.success(books)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e(TAG, "END edition search: Google Books lookup failed", e)
            Result.failure(e)
        }
    }

    private suspend fun compress(photo: File): ByteArray = withContext(Dispatchers.IO) {
        val compressed = File(photo.parentFile, "${photo.name}.upload")
        try {
            coverEncoder.encode(source = photo, target = compressed, maxSide = MAX_UPLOAD_SIDE)
            compressed.readBytes()
        } finally {
            compressed.delete()
        }
    }

    private fun searchQueries(cover: CoverText): List<String> {
        val title = cover.title.withoutQuotes()
        val author = cover.author?.withoutQuotes()?.substringBefore(',')?.trim()?.ifEmpty { null }
        return listOfNotNull(
            author?.let { "intitle:\"$title\" inauthor:\"$it\"" },
            listOfNotNull(title, author).joinToString(" "),
            "intitle:\"$title\"",
        )
    }

    private fun String.withoutQuotes(): String = replace("\"", " ").trim()

    private suspend fun search(query: String): List<IsbnBook> =
        googleBooksApi.searchVolumes(query = query, apiKey = googleBooksConfig.apiKey)
            .items.orEmpty()
            .mapNotNull { it.toIsbnBook() }

    private companion object {
        const val TAG = "CoverBookRepository"
        const val MAX_UPLOAD_SIDE = 1024
    }
}
