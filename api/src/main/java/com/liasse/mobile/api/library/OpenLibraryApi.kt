package com.liasse.mobile.api.library

import com.liasse.mobile.api.apimodels.OpenLibraryEdition
import com.liasse.mobile.api.apimodels.RecommendBookResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenLibraryApi {
    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("fields") fields: String = "key,title,author_name,cover_i,number_of_pages_median,subject",
        @Query("sort") sort: String = "readinglog",
        @Query("limit") limit: Int = 100,
    ): RecommendBookResponse

    @GET("api/books")
    suspend fun getEditionsByBibKeys(
        @Query("bibkeys") bibKeys: String,
        @Query("format") format: String = "json",
        @Query("jscmd") jscmd: String = "data",
    ): Map<String, OpenLibraryEdition>
}
