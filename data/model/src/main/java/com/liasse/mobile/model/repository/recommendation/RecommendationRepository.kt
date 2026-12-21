package com.liasse.mobile.model.repository.recommendation

import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.model.RecommendedBook
import com.liasse.mobile.model.toRecommendedBook
import com.liasse.mobile.sharedapp.logger.ILogger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

class RecommendationRepository internal constructor(
    private val api: GoogleBooksApi,
    private val config: GoogleBooksConfig,
    private val bookDao: BookDao,
    private val logger: ILogger,
    private val random: Random,
) : IRecommendationRepository {
    @Inject
    constructor(
        api: GoogleBooksApi,
        config: GoogleBooksConfig,
        bookDao: BookDao,
        logger: ILogger,
    ) : this(api, config, bookDao, logger, Random.Default)

    @Volatile
    private var shownIds: Set<String> = emptySet()

    override suspend fun getRecommendations(genres: List<String>): Result<List<RecommendedBook>> {
        logger.i(TAG, "START recommendations for ${genres.size} genres")
        return try {
            val perGenre = coroutineScope {
                genres.map { genre -> async { searchGenre(genre) } }.awaitAll()
            }
            val library = bookDao.getLibraryBooks()
            val ownedIds = library.map { it.id }.toSet()
            val ownedKeys = library.map { editionKey(it.title, it.author) }.toSet()

            val candidates = perGenre
                .map { it.shuffled(random) }
                .interleave()
                .distinctBy { it.id }
                .distinctBy { editionKey(it.title, it.author) }
                .filterNot { it.id in ownedIds || editionKey(it.title, it.author) in ownedKeys }
            val books = pick(candidates)
            shownIds = (shownIds + books.map { it.id }).toList().takeLast(MAX_REMEMBERED).toSet()

            logger.i(TAG, "END recommendations: ${books.size} books from ${candidates.size} candidates")
            Result.success(books)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(TAG, "END recommendations: Google Books search failed", e)
            Result.failure(e)
        }
    }

    private fun pick(candidates: List<RecommendedBook>): List<RecommendedBook> {
        val (seen, fresh) = candidates.partition { it.id in shownIds }
        return (fresh.sortedByDescending { it.pageCount > 0 } + seen.shuffled(random))
            .take(MAX_RECOMMENDATIONS)
    }

    private suspend fun searchGenre(genre: String): List<RecommendedBook> {
        val startIndex = random.nextInt(PAGES_TO_SAMPLE) * RESULTS_PER_GENRE
        val books = searchGenre(genre, startIndex)
        return if (books.isEmpty() && startIndex > 0) searchGenre(genre, startIndex = 0) else books
    }

    private suspend fun searchGenre(
        genre: String,
        startIndex: Int,
    ): List<RecommendedBook> = api.searchVolumes(
        query = "subject:\"${genre.replace("\"", "")}\"",
        apiKey = config.apiKey,
        maxResults = RESULTS_PER_GENRE,
        startIndex = startIndex,
    )
        .items.orEmpty()
        .mapNotNull { it.toRecommendedBook(searchedGenre = genre) }

    private fun editionKey(
        title: String,
        author: String,
    ) = "${title.trim().lowercase()}|${author.trim().lowercase()}"

    private fun <T> List<List<T>>.interleave(): List<T> {
        val longest = maxOfOrNull { it.size } ?: 0
        return (0 until longest).flatMap { index -> mapNotNull { it.getOrNull(index) } }
    }

    companion object {
        private const val TAG = "RecommendationRepository"
        private const val MAX_RECOMMENDATIONS = 10
        private const val RESULTS_PER_GENRE = 40
        private const val PAGES_TO_SAMPLE = 3
        private const val MAX_REMEMBERED = 200
    }
}
