package com.liasse.mobile.core.navigation

suspend fun <T> INavigation.withLock(block: suspend () -> T): T {
    setLocked(true)
    return try {
        block()
    } finally {
        setLocked(false)
    }
}
