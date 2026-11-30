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
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.Restaurant
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.repository.ClaimOrderResult
import tn.wakelni.courier.data.repository.CourierDeliveryRepository
import tn.wakelni.courier.util.ClaimPrecheckResult
import tn.wakelni.courier.util.ClaimRejectionReason
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthValidator
import tn.wakelni.courier.util.OrderEligibilityHelper

data class DeliveryRequestItem(
    val order: Order,
    val restaurant: Restaurant?,
)

data class DeliveryRequestsUiState(
    val isLoading: Boolean = false,
    val requests: List<DeliveryRequestItem> = emptyList(),
    val claimingOrderId: String? = null,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
)

data class ActiveDeliveryUiState(
    val isLoading: Boolean = false,
    val activeOrders: List<DeliveryRequestItem> = emptyList(),
    val selectedOrder: DeliveryRequestItem? = null,
    val errorMessage: String? = null,
)

class DeliveryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CourierDeliveryRepository(application.applicationContext)

    private val _requestsState = MutableStateFlow(DeliveryRequestsUiState())
    val requestsState: StateFlow<DeliveryRequestsUiState> = _requestsState.asStateFlow()

    private val _activeState = MutableStateFlow(ActiveDeliveryUiState())
    val activeState: StateFlow<ActiveDeliveryUiState> = _activeState.asStateFlow()

    private var boundProfile: UserProfile? = null
    private var requestsJob: Job? = null
    private var assignedJob: Job? = null
    private var selectedOrderJob: Job? = null

    private var rawAvailableOrders: List<Order> = emptyList()
    private val dismissedOrderIds = mutableSetOf<String>()

    fun bindCourier(profile: UserProfile?) {
        if (profile?.id == boundProfile?.id && profile?.suspended == boundProfile?.suspended) {
            boundProfile = profile
            return
        }
        boundProfile = profile
        requestsJob?.cancel()
        assignedJob?.cancel()
        selectedOrderJob?.cancel()
        rawAvailableOrders = emptyList()
        dismissedOrderIds.clear()

        if (profile == null ||
            CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized
        ) {
            _requestsState.value = DeliveryRequestsUiState()
            _activeState.value = ActiveDeliveryUiState()
            return
        }

        _requestsState.value = DeliveryRequestsUiState(isLoading = true)
        _activeState.value = ActiveDeliveryUiState(isLoading = true)

        requestsJob = viewModelScope.launch {
            repository.observeAvailableRequests().collect { result ->
                result.fold(
                    onSuccess = { orders ->
                        rawAvailableOrders = orders
                        publishFilteredRequests()
                    },
                    onFailure = { err ->
                        _requestsState.value = _requestsState.value.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage
                                ?: getApplication<Application>().getString(R.string.error_generic),
                        )
                    },
                )
            }
        }

        assignedJob = viewModelScope.launch {
            repository.observeAssignedOrders(profile.id).collect { result ->
                result.fold(
                    onSuccess = { orders ->
                        val active = OrderEligibilityHelper.filterActiveAssignedOrders(orders, profile.id)
                        val enriched = active.map { order ->
                            DeliveryRequestItem(order, repository.getRestaurant(order.restaurantId))
                        }
                        _activeState.value = _activeState.value.copy(
                            isLoading = false,
                            activeOrders = enriched,
                            selectedOrder = enriched.firstOrNull()
                                ?: _activeState.value.selectedOrder?.takeIf { sel ->
                                    orders.any { it.id == sel.order.id }
                                }?.let { prev ->
                                    val updated = orders.firstOrNull { it.id == prev.order.id }
                                    if (updated != null) prev.copy(order = updated) else null
                                },
                            errorMessage = null,
                        )
                    },
                    onFailure = { err ->
                        _activeState.value = _activeState.value.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage
                                ?: getApplication<Application>().getString(R.string.error_generic),
                        )
                    },
                )
            }
        }
    }

    fun observeOrderDetail(orderId: String) {
        selectedOrderJob?.cancel()
        selectedOrderJob = viewModelScope.launch {
            repository.observeOrder(orderId).collect { result ->
                result.fold(
                    onSuccess = { order ->
                        if (order == null) {
                            _activeState.value = _activeState.value.copy(selectedOrder = null)
                        } else {
                            val restaurant = repository.getRestaurant(order.restaurantId)
                            _activeState.value = _activeState.value.copy(
                                selectedOrder = DeliveryRequestItem(order, restaurant),
                            )
                        }
                    },
                    onFailure = { err ->
                        _activeState.value = _activeState.value.copy(
                            errorMessage = err.localizedMessage,
                        )
                    },
                )
            }
        }
    }

    fun acceptOrder(order: Order, onAccepted: (String) -> Unit) {
        when (val precheck = OrderEligibilityHelper.canAttemptClaim(boundProfile, order)) {
            is ClaimPrecheckResult.Rejected -> {
                _requestsState.value = _requestsState.value.copy(
                    errorMessage = mapClaimError(precheck.reason, null),
                )
                return
            }
            ClaimPrecheckResult.Eligible -> Unit
        }

        viewModelScope.launch {
            _requestsState.value = _requestsState.value.copy(
                claimingOrderId = order.id,
                errorMessage = null,
                feedbackMessage = null,
            )
            when (val res = repository.claimOrderAtomically(order.id)) {
                is ClaimOrderResult.Success -> {
                    _requestsState.value = _requestsState.value.copy(
                        claimingOrderId = null,
                        feedbackMessage = getApplication<Application>()
                            .getString(R.string.msg_order_claimed, order.id.take(8)),
                    )
                    observeOrderDetail(res.orderId)
                    onAccepted(res.orderId)
                }
                is ClaimOrderResult.Rejected -> {
                    _requestsState.value = _requestsState.value.copy(
                        claimingOrderId = null,
                        errorMessage = mapClaimError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    /**
     * Dismisses a request from the courier's local queue.
     * Note: firestore.rules does not support a courier-side Firestore rejection field on READY orders.
     */
    fun dismissRequest(orderId: String) {
        dismissedOrderIds.add(orderId)
        viewModelScope.launch {
            publishFilteredRequests()
        }
    }

    fun clearFeedback() {
        _requestsState.value = _requestsState.value.copy(
            errorMessage = null,
            feedbackMessage = null,
        )
    }

    private suspend fun publishFilteredRequests() {
        val eligible = OrderEligibilityHelper.filterAvailableRequests(rawAvailableOrders, dismissedOrderIds)
        val enriched = eligible.map { order ->
            DeliveryRequestItem(order, repository.getRestaurant(order.restaurantId))
        }
        _requestsState.value = _requestsState.value.copy(
            isLoading = false,
            requests = enriched,
            errorMessage = null,
        )
    }

    private fun mapClaimError(reason: ClaimRejectionReason, raw: String?): String {
        val ctx = getApplication<Application>()
        return when (reason) {
            ClaimRejectionReason.NOT_AUTHORIZED_COURIER ->
                ctx.getString(R.string.error_role_not_courier)
            ClaimRejectionReason.ORDER_MISSING ->
                ctx.getString(R.string.error_order_missing)
            ClaimRejectionReason.ALREADY_ASSIGNED ->
                ctx.getString(R.string.error_order_already_claimed)
            ClaimRejectionReason.ORDER_NOT_READY ->
                raw ?: ctx.getString(R.string.error_order_not_ready)
        }
    }
}

