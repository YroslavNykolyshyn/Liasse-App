package com.liasse.mobile.scanner.cover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.cover.CoverRecognition
import com.liasse.mobile.model.cover.CoverText
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.cover.ICoverBookRepository
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.scanner.manualFormFor
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

@HiltViewModel(assistedFactory = CoverScanViewModel.Factory::class)
class CoverScanViewModel @AssistedInject constructor(
    @Assisted private val entryStatus: ReadingStatus,
    private val coverBookRepository: ICoverBookRepository,
    private val settingsRepository: ISettingsRepository,
    private val authRepository: IAuthRepository,
    private val networkMonitor: INetworkMonitor,
    private val navigation: INavigation,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CoverScanUIState())
    val uiState: StateFlow<CoverScanUIState> = _uiState.asStateFlow()

    private var photo: File? = null
    private var recognizedCover: CoverText? = null
    private var quotaJob: Job? = null

    @AssistedFactory
    interface Factory {
        fun create(entryStatus: ReadingStatus): CoverScanViewModel
    }

    init {
        viewModelScope.launch {
            combine(authRepository.authState, settingsRepository.settings) { auth, settings ->
                accessFor(auth, settings.isAiEnabled)
            }.collect { access ->
                _uiState.update { it.copy(access = access) }
                loadQuotaIfNeeded()
            }
        }
    }

    fun onAction(action: CoverScanUIAction) {
        when (action) {
            CoverScanUIAction.OnBarcodeSelected,
            CoverScanUIAction.OnNotNowClicked,
            -> {
                startOver()
                _uiState.update { it.copy(isCoverSelected = false) }
            }

            CoverScanUIAction.OnCoverSelected -> {
                _uiState.update { it.copy(isCoverSelected = true) }
                loadQuotaIfNeeded()
            }

            CoverScanUIAction.OnSignInClicked -> navigation.switchTab(Preferences)

            CoverScanUIAction.OnTurnOnAiClicked -> turnOnAi()

            CoverScanUIAction.OnCameraUnavailable -> {
                logger.w(TAG, "Camera could not be started")
                _uiState.update { it.copy(isCameraUnavailable = true) }
            }

            CoverScanUIAction.OnCaptureStarted -> _uiState.update { it.copy(isCapturing = true) }

            is CoverScanUIAction.OnPhotoTaken -> onPhotoTaken(action.photo)

            CoverScanUIAction.OnCaptureFailed -> {
                if (!_uiState.value.isCapturing) return
                logger.w(TAG, "Cover photo could not be taken")
                _uiState.update { it.copy(isCapturing = false, phase = CoverPhase.Failed(isOffline = false)) }
            }

            CoverScanUIAction.OnRetryClicked -> retry()

            CoverScanUIAction.OnTakeAnotherPhotoClicked -> startOver()

            CoverScanUIAction.OnAddManuallyClicked -> openManualForm()

            CoverScanUIAction.OnBooksShown -> startOver()
        }
    }

    override fun onCleared() {
        discardPhoto()
    }

    private fun accessFor(
        auth: AuthState,
        isAiEnabled: Boolean,
    ): CoverAccess = when (auth) {
        AuthState.Unavailable -> CoverAccess.UNAVAILABLE
        AuthState.Loading -> CoverAccess.LOADING
        AuthState.SignedOut -> CoverAccess.SIGNED_OUT
        is AuthState.SignedIn -> if (isAiEnabled) CoverAccess.READY else CoverAccess.CONSENT_NEEDED
    }

    private fun turnOnAi() {
        viewModelScope.launchCatching(onError = { logger.e(TAG, "Failed to turn on AI features", it) }) {
            settingsRepository.setAiEnabled(true)
        }
    }

    private fun loadQuotaIfNeeded() {
        val state = _uiState.value
        if (state.access != CoverAccess.READY || !state.isCoverSelected || state.quota != null) return
        if (quotaJob?.isActive == true) return
        quotaJob = viewModelScope.launch {
            val quota = coverBookRepository.getQuota() ?: return@launch
            _uiState.update { it.copy(quota = it.quota ?: quota) }
            showLimitIfReached()
        }
    }

    private fun showLimitIfReached() {
        _uiState.update {
            if (it.phase == CoverPhase.Camera && it.quota?.remaining == 0) {
                it.copy(phase = CoverPhase.LimitReached)
            } else {
                it
            }
        }
    }

    private fun onPhotoTaken(taken: File) {
        if (!_uiState.value.isCapturing) {
            taken.delete()
            return
        }
        photo = taken
        _uiState.update { it.copy(isCapturing = false) }
        recognize(taken)
    }

    private fun retry() {
        val cover = recognizedCover
        val taken = photo
        when {
            cover != null -> search { findEditions(cover) }
            taken != null -> recognize(taken)
            else -> startOver()
        }
    }

    private fun recognize(taken: File) = search {
        if (!networkMonitor.isOnline()) {
            showFailure()
            return@search
        }
        when (val result = coverBookRepository.recognizeCover(taken)) {
            is CoverRecognition.Recognized -> {
                discardPhoto()
                recognizedCover = result.cover
                _uiState.update { it.copy(quota = result.quota) }
                findEditions(result.cover)
            }

            is CoverRecognition.Unreadable -> {
                discardPhoto()
                _uiState.update { it.copy(quota = result.quota, phase = CoverPhase.Unreadable) }
            }

            CoverRecognition.LimitReached -> {
                discardPhoto()
                _uiState.update {
                    it.copy(quota = it.quota?.copy(remaining = 0), phase = CoverPhase.LimitReached)
                }
            }

            CoverRecognition.Failed -> showFailure()
        }
    }

    private suspend fun findEditions(cover: CoverText) {
        coverBookRepository.findEditions(cover)
            .onSuccess { books ->
                if (books.isEmpty()) openManualForm() else _uiState.update { it.copy(foundBooks = books) }
            }
            .onFailure { showFailure() }
    }

    private fun search(block: suspend () -> Unit) {
        if (_uiState.value.phase == CoverPhase.Searching) return
        _uiState.update { it.copy(phase = CoverPhase.Searching) }
        viewModelScope.launch { block() }
    }

    private suspend fun showFailure() {
        val isOffline = !networkMonitor.isOnline()
        _uiState.update { it.copy(phase = CoverPhase.Failed(isOffline)) }
    }

    private fun openManualForm() {
        navigation.replace(manualFormFor(entryStatus, recognizedCover))
    }

    private fun startOver() {
        discardPhoto()
        recognizedCover = null
        _uiState.update { it.copy(phase = CoverPhase.Camera, isCapturing = false, foundBooks = emptyList()) }
        showLimitIfReached()
    }

    private fun discardPhoto() {
        photo?.delete()
        photo = null
    }

    private companion object {
        const val TAG = "CoverScanViewModel"
    }
}
