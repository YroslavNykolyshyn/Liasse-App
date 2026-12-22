package com.liasse.mobile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.Guide
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.sync.SYNCING_PILL_DELAY
import com.liasse.mobile.sync.shownAfter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    repository: ISettingsRepository,
    syncController: ISyncController,
    bookRepository: IBookRepository,
    navigation: INavigation,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> = flow {
        if (!repository.settings.first().isGuideSeen) navigation.goTo(Guide)
        emitAll(repository.settings)
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isSyncingPillVisible: StateFlow<Boolean> = syncController.status
        .map { it.isSyncing }
        .shownAfter(SYNCING_PILL_DELAY, libraryHasBooks = bookRepository.observeHasBooks())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
