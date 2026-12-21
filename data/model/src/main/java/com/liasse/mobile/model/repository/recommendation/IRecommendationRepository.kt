package com.liasse.mobile.model.repository.recommendation

import com.liasse.mobile.model.RecommendedBook

interface IRecommendationRepository {
    suspend fun getRecommendations(genres: List<String>): Result<List<RecommendedBook>>
}
