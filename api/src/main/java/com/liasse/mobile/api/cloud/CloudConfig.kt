package com.liasse.mobile.api.cloud

data class CloudConfig(
    val supabaseUrl: String,
    val publishableKey: String,
    val googleWebClientId: String,
) {
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && publishableKey.isNotBlank() && googleWebClientId.isNotBlank()
}
