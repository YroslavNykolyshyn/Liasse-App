package com.bc.api.cloud

/** Cloud settings supplied at build time. All three are public identifiers, not secrets. */
data class CloudConfig(
    val supabaseUrl: String,
    val publishableKey: String,
    val googleWebClientId: String,
) {
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && publishableKey.isNotBlank() && googleWebClientId.isNotBlank()
}
