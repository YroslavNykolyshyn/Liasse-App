package com.liasse.mobile.api.di

import com.liasse.mobile.api.BuildConfig
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.api.library.OpenLibraryApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val OPEN_LIBRARY_BASE_URL = "https://openlibrary.org/"
    private const val GOOGLE_BOOKS_BASE_URL = "https://www.googleapis.com/"

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        client: OkHttpClient,
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(OPEN_LIBRARY_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideOpenLibraryApi(
        retrofit: Retrofit,
    ): OpenLibraryApi {
        return retrofit.create(OpenLibraryApi::class.java)
    }

    @Provides
    @Singleton
    fun provideGoogleBooksApi(
        retrofit: Retrofit,
    ): GoogleBooksApi {
        return retrofit.newBuilder()
            .baseUrl(GOOGLE_BOOKS_BASE_URL)
            .build()
            .create(GoogleBooksApi::class.java)
    }

    @Provides
    fun provideGoogleBooksConfig() = GoogleBooksConfig(apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY)
}
