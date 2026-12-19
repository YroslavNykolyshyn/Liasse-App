package com.liasse.mobile.api.books

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleBooksApi {
    @GET("books/v1/volumes")
    suspend fun searchVolumes(
        @Query("q") query: String,
        @Query("key") apiKey: String?,
        @Query("printType") printType: String = "books",
        @Query("maxResults") maxResults: Int = 20,
        @Query("startIndex") startIndex: Int = 0,
    ): GoogleBooksResponse
}
