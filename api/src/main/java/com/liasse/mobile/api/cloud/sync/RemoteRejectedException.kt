package com.liasse.mobile.api.cloud.sync

class RemoteRejectedException(
    val code: String?,
    message: String?,
    cause: Throwable,
) : Exception(message, cause) {

    val isUniqueViolation: Boolean get() = code == "23505"
}
