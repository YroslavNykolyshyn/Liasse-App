package com.liasse.mobile.model.repository.recommendation

import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.model.RecommendedBook
import com.liasse.mobile.model.toRecommendedBook
import com.liasse.mobile.sharedapp.logger.ILogger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class RecommendationRepository @Inject constructor(
    private val api: GoogleBooksApi,
    private val config: GoogleBooksConfig,
    private val logger: ILogger,
) : IRecommendationRepository {

    override suspend fun getRecommendations(genres: List<String>): Result<List<RecommendedBook>> {
        logger.i(TAG, "START recommendations for ${genres.size} genres")
        return try {
            val perGenre = coroutineScope {
                genres.map { genre -> async { searchGenre(genre) } }.awaitAll()
            }
            val books = perGenre.interleave()
                .distinctBy { it.id }
                .distinctBy { "${it.title.lowercase()}|${it.author.lowercase()}" }
                .sortedByDescending { it.pageCount > 0 }
                .take(MAX_RECOMMENDATIONS)
            logger.i(TAG, "END recommendations: ${books.size} books")
            Result.success(books)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(TAG, "END recommendations: Google Books search failed", e)
            Result.failure(e)
        }
    }

    private suspend fun searchGenre(genre: String): List<RecommendedBook> =
        api.searchVolumes(
            query = "subject:\"${genre.replace("\"", "")}\"",
            apiKey = config.apiKey,
            maxResults = RESULTS_PER_GENRE,
        )
            .items.orEmpty()
            .mapNotNull { it.toRecommendedBook(searchedGenre = genre) }

    private fun <T> List<List<T>>.interleave(): List<T> {
        val longest = maxOfOrNull { it.size } ?: 0
        return (0 until longest).flatMap { index -> mapNotNull { it.getOrNull(index) } }
    }

    companion object {
        private const val TAG = "RecommendationRepository"
        private const val MAX_RECOMMENDATIONS = 10
        private const val RESULTS_PER_GENRE = 40
    }
}
