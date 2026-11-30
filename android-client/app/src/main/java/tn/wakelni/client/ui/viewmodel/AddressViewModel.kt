package tn.wakelni.client.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.repository.AddressRepository

data class AddressUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: String? = null,
    val errorMessage: String? = null,
) {
    val selectedAddress: Address?
        get() = addresses.find { it.id == selectedAddressId } ?: addresses.firstOrNull()
}

/**
 * Pure helper for choosing which address ID should be selected when the list updates.
 */
object AddressSelector {
    fun resolveSelectedId(addresses: List<Address>, preferredId: String?): String? {
        if (addresses.isEmpty()) return null
        if (preferredId != null && addresses.any { it.id == preferredId }) {
            return preferredId
        }
        return addresses.first().id
    }
}

class AddressViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AddressRepository(application.applicationContext)
    private val prefs = application.getSharedPreferences("wakelni_addresses", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(AddressUiState())
    val uiState: StateFlow<AddressUiState> = _uiState.asStateFlow()

    private var activeUid: String? = null
    private var observeJob: Job? = null

    fun bindUser(uid: String?) {
        if (uid == activeUid) return
        activeUid = uid
        observeJob?.cancel()

        if (uid == null) {
            _uiState.value = AddressUiState()
            return
        }

        val savedDefault = prefs.getString("default_$uid", null)
        _uiState.value = AddressUiState(isLoading = true, selectedAddressId = savedDefault)

        observeJob = viewModelScope.launch {
            repository.observeAddresses(uid).collect { result ->
                result.fold(
                    onSuccess = { list ->
                        val nextSelected = AddressSelector.resolveSelectedId(
                            list,
                            _uiState.value.selectedAddressId ?: savedDefault,
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            addresses = list,
                            selectedAddressId = nextSelected,
                            errorMessage = null,
                        )
                    },
                    onFailure = { err ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load addresses",
                        )
                    },
                )
            }
        }
    }

    fun selectAddress(addressId: String) {
        val uid = activeUid ?: return
        prefs.edit().putString("default_$uid", addressId).apply()
        _uiState.value = _uiState.value.copy(selectedAddressId = addressId)
    }

    fun saveAddress(address: Address, onSuccess: () -> Unit = {}) {
        val uid = activeUid ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            repository.saveAddress(uid, address).fold(
                onSuccess = { savedId ->
                    prefs.edit().putString("default_$uid", savedId).apply()
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        selectedAddressId = savedId,
                    )
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = err.localizedMessage ?: "Failed to save address",
                    )
                },
            )
        }
    }

    fun deleteAddress(addressId: String) {
        val uid = activeUid ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(errorMessage = null)
            repository.deleteAddress(uid, addressId).onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = err.localizedMessage ?: "Failed to delete address",
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

