package tn.wakelni.client.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.DeliverySettings
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.repository.CheckoutRepository
import tn.wakelni.client.data.repository.OrderSubmitter
import tn.wakelni.client.data.repository.OrderValidationException
import tn.wakelni.client.util.OrderValidationError

data class CheckoutUiState(
    val settings: DeliverySettings = DeliverySettings(),
    val isLoadingSettings: Boolean = false,
    val isSubmitting: Boolean = false,
    val placedOrderId: String? = null,
    val validationError: OrderValidationError? = null,
    val errorMessage: String? = null,
)

/**
 * Coordinates delivery settings loading, duplicate-submission prevention, and order placement.
 */
class CheckoutCoordinator(
    private val submitter: OrderSubmitter,
) {
    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    suspend fun loadSettings() {
        _uiState.value = _uiState.value.copy(isLoadingSettings = true)
        submitter.fetchDeliverySettings().fold(
            onSuccess = { s ->
                _uiState.value = _uiState.value.copy(isLoadingSettings = false, settings = s)
            },
            onFailure = {
                _uiState.value = _uiState.value.copy(isLoadingSettings = false)
            },
        )
    }

    suspend fun placeOrder(
        client: UserProfile,
        restaurantId: String?,
        cartItems: List<CartItem>,
        deliveryAddress: Address?,
        onOrderSuccess: () -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return

        if (cartItems.isEmpty() || restaurantId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(validationError = OrderValidationError.EMPTY_CART)
            return
        }
        if (deliveryAddress == null) {
            _uiState.value = _uiState.value.copy(validationError = OrderValidationError.MISSING_ADDRESS)
            return
        }

        _uiState.value = _uiState.value.copy(
            isSubmitting = true,
            validationError = null,
            errorMessage = null,
        )

        submitter.submitOrder(client, restaurantId, cartItems, deliveryAddress).fold(
            onSuccess = { orderId ->
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    placedOrderId = orderId,
                )
                onOrderSuccess()
            },
            onFailure = { err ->
                val vErr = (err as? OrderValidationException)?.error
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    validationError = vErr,
                    errorMessage = if (vErr == null) err.localizedMessage ?: "Order failed" else null,
                )
            },
        )
    }

    fun reset() {
        _uiState.value = CheckoutUiState(settings = _uiState.value.settings)
    }
}

class CheckoutViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = CheckoutCoordinator(CheckoutRepository(application.applicationContext))
    val uiState: StateFlow<CheckoutUiState> = coordinator.uiState

    fun loadSettings() {
        viewModelScope.launch { coordinator.loadSettings() }
    }

    fun placeOrder(
        client: UserProfile,
        restaurantId: String?,
        cartItems: List<CartItem>,
        deliveryAddress: Address?,
        onOrderSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            coordinator.placeOrder(client, restaurantId, cartItems, deliveryAddress, onOrderSuccess)
        }
    }

    fun reset() {
        coordinator.reset()
    }
}

