package tn.wakelni.client.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.client.R
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.repository.AuthErrorReason
import tn.wakelni.client.data.repository.AuthRepository
import tn.wakelni.client.data.repository.AuthResult

data class AuthUiState(
    val isInitializing: Boolean = true,
    val isBusy: Boolean = false,
    val profile: UserProfile? = null,
    val errorMessage: String? = null,
    val resetSuccess: Boolean = false,
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isInitializing = true, errorMessage = null)
            when (val res = repository.restoreSession()) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isInitializing = false,
                        profile = res.data,
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isInitializing = false,
                        profile = null,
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
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isBusy = false, profile = res.data)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun register(name: String, email: String, phone: String, password: String, language: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null)
            when (val res = repository.register(name, email, phone, password, language)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isBusy = false, profile = res.data)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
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
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isBusy = false, resetSuccess = true)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        errorMessage = mapError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    fun signOut() {
        _uiState.value = AuthUiState(isInitializing = false, profile = null)
        viewModelScope.launch {
            repository.signOut()
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, resetSuccess = false)
    }

    private fun mapError(reason: AuthErrorReason, raw: String?): String {
        val ctx = getApplication<Application>()
        return when (reason) {
            AuthErrorReason.FIREBASE_NOT_CONFIGURED -> ctx.getString(R.string.error_firebase_not_configured)
            AuthErrorReason.INVALID_CREDENTIALS -> ctx.getString(R.string.error_invalid_credentials)
            AuthErrorReason.EMAIL_ALREADY_IN_USE -> ctx.getString(R.string.error_email_in_use)
            AuthErrorReason.NETWORK_ERROR -> ctx.getString(R.string.error_network)
            AuthErrorReason.PROFILE_MISSING -> ctx.getString(R.string.error_profile_missing)
            AuthErrorReason.ROLE_NOT_CLIENT -> ctx.getString(R.string.error_role_not_client)
            AuthErrorReason.ACCOUNT_SUSPENDED -> ctx.getString(R.string.error_account_suspended)
            AuthErrorReason.OTHER -> raw ?: ctx.getString(R.string.error_generic)
        }
    }
}

