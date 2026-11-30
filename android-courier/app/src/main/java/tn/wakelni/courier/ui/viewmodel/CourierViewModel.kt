package tn.wakelni.courier.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.CourierAvailability
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.repository.CourierAuthRepository
import tn.wakelni.courier.data.repository.CourierAuthResult
import tn.wakelni.courier.service.CourierNotifier
import tn.wakelni.courier.util.CourierAuthErrorReason
import tn.wakelni.courier.util.CourierAuthValidator

data class CourierUiState(
    val isInitializing: Boolean = true,
    val isBusy: Boolean = false,
    val isUpdatingAvailability: Boolean = false,
    val profile: UserProfile? = null,
    val availability: CourierAvailability = CourierAvailability.OFFLINE,
    val errorMessage: String? = null,
    val resetSuccess: Boolean = false,
)

class CourierViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CourierAuthRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(CourierUiState())
    val uiState: StateFlow<CourierUiState> = _uiState.asStateFlow()

    private var profileJob: Job? = null

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isInitializing = true, errorMessage = null)
            when (val res = repository.restoreSession()) {
                is CourierAuthResult.Success -> {
                    val profile = res.data
                    _uiState.value = _uiState.value.copy(
                        isInitializing = false,
                        profile = profile,
                        availability = CourierAuthValidator.mapAvailability(profile?.isAvailable),
                    )
                    if (profile != null) {
                        startObservingProfile(profile.id)
                    }
                }
                is CourierAuthResult.Error -> {
                    profileJob?.cancel()
                    _uiState.value = _uiState.value.copy(
                        isInitializing = false,
                        profile = null,
                        availability = CourierAvailability.OFFLINE,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null)
            when (val res = repository.signIn(email, password)) {
                is CourierAuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        profile = res.data,
                        availability = CourierAuthValidator.mapAvailability(res.data.isAvailable),
                    )
                    startObservingProfile(res.data.id)
                }
                is CourierAuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        profile = null,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun toggleAvailability(targetAvailable: Boolean) {
        val currentProfile = _uiState.value.profile ?: return
        if (!CourierAuthValidator.canToggleAvailability(currentProfile)) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdatingAvailability = true, errorMessage = null)
            when (val res = repository.updateAvailability(currentProfile.id, targetAvailable)) {
                is CourierAuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isUpdatingAvailability = false,
                        availability = CourierAuthValidator.mapAvailability(targetAvailable),
                        profile = currentProfile.copy(isAvailable = targetAvailable),
                    )
                }
                is CourierAuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isUpdatingAvailability = false,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, resetSuccess = false)
            when (val res = repository.sendPasswordReset(email)) {
                is CourierAuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isBusy = false, resetSuccess = true)
                }
                is CourierAuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null, resetSuccess = false)
    }

    fun signOut() {
        profileJob?.cancel()
        CourierNotifier.clearDeduplication()
        _uiState.value = CourierUiState(isInitializing = false)
        viewModelScope.launch {
            repository.signOut()
        }
    }

    private fun startObservingProfile(uid: String) {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            repository.observeCourierProfile(uid).collect { res ->
                when (res) {
                    is CourierAuthResult.Success -> {
                        _uiState.value = _uiState.value.copy(
                            profile = res.data,
                            availability = CourierAuthValidator.mapAvailability(res.data.isAvailable),
                        )
                    }
                    is CourierAuthResult.Error -> {
                        profileJob?.cancel()
                        _uiState.value = _uiState.value.copy(
                            profile = null,
                            availability = CourierAvailability.OFFLINE,
                            errorMessage = mapError(res.reason, res.rawMessage),
                        )
                    }
                }
            }
        }
    }

    private fun mapError(reason: CourierAuthErrorReason, raw: String?): String {
        val ctx = getApplication<Application>()
        return when (reason) {
            CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED ->
                ctx.getString(R.string.error_firebase_not_configured)
            CourierAuthErrorReason.PROFILE_MISSING ->
                ctx.getString(R.string.error_profile_missing)
            CourierAuthErrorReason.ROLE_NOT_COURIER ->
                ctx.getString(R.string.error_role_not_courier)
            CourierAuthErrorReason.ACCOUNT_SUSPENDED ->
                ctx.getString(R.string.error_account_suspended)
            CourierAuthErrorReason.OTHER ->
                raw ?: ctx.getString(R.string.error_generic)
        }
    }
}

