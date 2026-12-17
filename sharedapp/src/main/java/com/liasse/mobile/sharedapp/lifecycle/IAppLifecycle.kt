package com.liasse.mobile.sharedapp.lifecycle

import kotlinx.coroutines.flow.Flow

interface IAppLifecycle {
    val isForegroundFlow: Flow<Boolean>
}
