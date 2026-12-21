package com.liasse.mobile.api.cloud.sync

class RemoteNotAllowedException(
    message: String?,
    cause: Throwable,
) : Exception(message, cause)
