package com.liasse.mobile.api.books

import android.content.Context
import android.content.pm.PackageManager
import okhttp3.Interceptor
import okhttp3.Response
import java.security.MessageDigest

class AndroidAppHeadersInterceptor(
    private val context: Context,
) : Interceptor {

    private val certificateSha1: String? by lazy { readSigningCertificateSha1() }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header(HEADER_PACKAGE, context.packageName)
            .apply { certificateSha1?.let { header(HEADER_CERT, it) } }
            .build()
        return chain.proceed(request)
    }

    private fun readSigningCertificateSha1(): String? = runCatching {
        val signingInfo = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo
            ?: return null
        val signers = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        val certificate = signers?.firstOrNull() ?: return null
        MessageDigest.getInstance("SHA-1")
            .digest(certificate.toByteArray())
            .joinToString("") { "%02X".format(it) }
    }.getOrNull()

    private companion object {
        const val HEADER_PACKAGE = "X-Android-Package"
        const val HEADER_CERT = "X-Android-Cert"
    }
}
