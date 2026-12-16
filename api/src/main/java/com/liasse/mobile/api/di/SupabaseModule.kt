package com.liasse.mobile.api.di

import com.liasse.mobile.api.BuildConfig
import com.liasse.mobile.api.cloud.CloudConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import jakarta.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {

    @Provides
    @Singleton
    fun provideCloudConfig() = CloudConfig(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
    )

    @Provides
    @Singleton
    fun provideSupabaseClient(config: CloudConfig): SupabaseClient =
        createSupabaseClient(
            supabaseUrl = config.supabaseUrl,
            supabaseKey = config.publishableKey,
        ) {
            defaultSerializer = KotlinXSerializer(cloudJson)
            install(Auth)
            install(Functions)
            install(Postgrest)
            install(Storage)
        }

    val cloudJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }
}
