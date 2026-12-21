package com.liasse.mobile.api.cloud.sync

internal enum class RemoteErrorKind { RowRejected, NotAllowed, Temporary }

internal fun postgrestErrorKind(
    code: String?,
    statusCode: Int,
): RemoteErrorKind = when {
    isNotAllowedStatus(statusCode) || isNotAllowedCode(code) -> RemoteErrorKind.NotAllowed
    isBadRowCode(code) -> RemoteErrorKind.RowRejected
    else -> RemoteErrorKind.Temporary
}

internal fun storageErrorKind(statusCode: Int): RemoteErrorKind = when {
    isNotAllowedStatus(statusCode) -> RemoteErrorKind.NotAllowed
    isRefusedObjectStatus(statusCode) -> RemoteErrorKind.RowRejected
    else -> RemoteErrorKind.Temporary
}

private fun isNotAllowedStatus(statusCode: Int) = statusCode == 401 || statusCode == 403

private fun isNotAllowedCode(code: String?) = code == INSUFFICIENT_PRIVILEGE || code?.startsWith(JWT_ERRORS) == true

private fun isBadRowCode(code: String?) =
    code != null && (code.startsWith(DATA_EXCEPTION) || code.startsWith(CONSTRAINT_VIOLATION))

private const val INSUFFICIENT_PRIVILEGE = "42501"
private const val JWT_ERRORS = "PGRST3"
private const val DATA_EXCEPTION = "22"
private const val CONSTRAINT_VIOLATION = "23"
