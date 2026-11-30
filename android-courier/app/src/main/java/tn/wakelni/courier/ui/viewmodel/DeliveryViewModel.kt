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
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.Restaurant
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.repository.ClaimOrderResult
import tn.wakelni.courier.data.repository.CourierDeliveryRepository
import tn.wakelni.courier.data.repository.TransitionOrderResult
import tn.wakelni.courier.service.CourierLocationService
import tn.wakelni.courier.service.CourierNotifier
import tn.wakelni.courier.util.ClaimPrecheckResult
import tn.wakelni.courier.util.ClaimRejectionReason
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthValidator
import tn.wakelni.courier.util.CourierHistoryHelper
import tn.wakelni.courier.util.CourierTrackingHelper
import tn.wakelni.courier.util.OrderEligibilityHelper
import tn.wakelni.courier.util.TransitionPrecheckResult
import tn.wakelni.courier.util.TransitionRejectionReason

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
    val isTransitioning: Boolean = false,
    val activeOrders: List<DeliveryRequestItem> = emptyList(),
    val selectedOrder: DeliveryRequestItem? = null,
    val errorMessage: String? = null,
    val statusFeedback: String? = null,
)

data class DeliveryHistoryUiState(
    val isLoading: Boolean = false,
    val items: List<DeliveryRequestItem> = emptyList(),
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
)

class DeliveryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CourierDeliveryRepository(application.applicationContext)

    private val _requestsState = MutableStateFlow(DeliveryRequestsUiState())
    val requestsState: StateFlow<DeliveryRequestsUiState> = _requestsState.asStateFlow()

    private val _activeState = MutableStateFlow(ActiveDeliveryUiState())
    val activeState: StateFlow<ActiveDeliveryUiState> = _activeState.asStateFlow()

    private val _historyState = MutableStateFlow(DeliveryHistoryUiState())
    val historyState: StateFlow<DeliveryHistoryUiState> = _historyState.asStateFlow()

    private var boundProfile: UserProfile? = null
    private var requestsJob: Job? = null
    private var assignedJob: Job? = null
    private var selectedOrderJob: Job? = null

    private var rawAvailableOrders: List<Order> = emptyList()
    private var allCompletedOrders: List<Order> = emptyList()
    private var visibleHistoryLimit: Int = CourierHistoryHelper.PAGE_SIZE
    private val dismissedOrderIds = mutableSetOf<String>()

    private var initialRequestsLoaded = false
    private var knownRequestIds: Set<String> = emptySet()
    private var initialAssignedLoaded = false
    private var knownAssignedStatuses: Map<String, String> = emptyMap()

    fun bindCourier(profile: UserProfile?) {
        if (profile != null && profile.isAvailable != true) {
            stopLocationSharing()
        }
        if (profile?.id == boundProfile?.id && profile?.suspended == boundProfile?.suspended) {
            boundProfile = profile
            return
        }
        boundProfile = profile
        requestsJob?.cancel()
        assignedJob?.cancel()
        selectedOrderJob?.cancel()
        rawAvailableOrders = emptyList()
        allCompletedOrders = emptyList()
        visibleHistoryLimit = CourierHistoryHelper.PAGE_SIZE
        dismissedOrderIds.clear()
        initialRequestsLoaded = false
        knownRequestIds = emptySet()
        initialAssignedLoaded = false
        knownAssignedStatuses = emptyMap()

        if (profile == null ||
            CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized
        ) {
            stopLocationSharing()
            _requestsState.value = DeliveryRequestsUiState()
            _activeState.value = ActiveDeliveryUiState()
            _historyState.value = DeliveryHistoryUiState()
            return
        }
        if (profile.isAvailable != true) {
            stopLocationSharing()
        }

        _requestsState.value = DeliveryRequestsUiState(isLoading = true)
        _activeState.value = ActiveDeliveryUiState(isLoading = true)
        _historyState.value = DeliveryHistoryUiState(isLoading = true)

        requestsJob = viewModelScope.launch {
            repository.observeAvailableRequests().collect { result ->
                result.fold(
                    onSuccess = { orders ->
                        val eligibleIds = OrderEligibilityHelper
                            .filterAvailableRequests(orders, dismissedOrderIds)
                            .map { it.id }
                            .toSet()
                        if (initialRequestsLoaded && boundProfile?.isAvailable == true) {
                            eligibleIds
                                .filter { it !in knownRequestIds }
                                .forEach { newOrderId ->
                                    CourierNotifier.notifyNewRequest(getApplication(), newOrderId)
                                }
                        } else {
                            initialRequestsLoaded = true
                        }
                        knownRequestIds = eligibleIds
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
                        if (initialAssignedLoaded) {
                            orders.forEach { order ->
                                val prevStatus = knownAssignedStatuses[order.id]
                                if (prevStatus != null && prevStatus != order.status) {
                                    if (order.status == OrderStatus.CANCELLED.name ||
                                        order.status == OrderStatus.REJECTED.name
                                    ) {
                                        CourierNotifier.notifyOrderCancelledOrReassigned(
                                            getApplication(),
                                            order.id,
                                            order.status,
                                        )
                                    } else {
                                        CourierNotifier.notifyAssignedOrderUpdate(
                                            getApplication(),
                                            order.id,
                                            order.status,
                                        )
                                    }
                                }
                            }
                            knownAssignedStatuses.forEach { (prevId, prevStatus) ->
                                val stillAssigned = orders.any { it.id == prevId }
                                val wasActive = OrderEligibilityHelper.isActiveDeliveryStatus(
                                    OrderEligibilityHelper.parseStatus(prevStatus),
                                )
                                if (!stillAssigned && wasActive) {
                                    CourierNotifier.notifyOrderCancelledOrReassigned(
                                        getApplication(),
                                        prevId,
                                        "REASSIGNED",
                                    )
                                }
                            }
                        } else {
                            initialAssignedLoaded = true
                        }
                        knownAssignedStatuses = orders.associate { it.id to it.status }

                        val active = OrderEligibilityHelper.filterActiveAssignedOrders(orders, profile.id)
                        val enrichedActive = active.map { order ->
                            DeliveryRequestItem(order, repository.getRestaurant(order.restaurantId))
                        }
                        _activeState.value = _activeState.value.copy(
                            isLoading = false,
                            activeOrders = enrichedActive,
                            selectedOrder = enrichedActive.firstOrNull()
                                ?: _activeState.value.selectedOrder?.takeIf { sel ->
                                    orders.any { it.id == sel.order.id }
                                }?.let { prev ->
                                    val updated = orders.firstOrNull { it.id == prev.order.id }
                                    if (updated != null) prev.copy(order = updated) else null
                                },
                            errorMessage = null,
                        )

                        allCompletedOrders = CourierHistoryHelper.filterCompletedHistory(orders, profile.id)
                        publishHistoryPage()
                    },
                    onFailure = { err ->
                        val msg = err.localizedMessage
                            ?: getApplication<Application>().getString(R.string.error_generic)
                        _activeState.value = _activeState.value.copy(
                            isLoading = false,
                            errorMessage = msg,
                        )
                        _historyState.value = _historyState.value.copy(
                            isLoading = false,
                            errorMessage = msg,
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
                        if (order == null || CourierTrackingHelper.shouldStopTracking(order)) {
                            stopLocationSharing()
                        }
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

    fun loadMoreHistory() {
        visibleHistoryLimit += CourierHistoryHelper.PAGE_SIZE
        viewModelScope.launch {
            publishHistoryPage()
        }
    }

    private suspend fun publishHistoryPage() {
        val page = CourierHistoryHelper.paginateHistory(allCompletedOrders, visibleHistoryLimit)
        val enriched = page.map { order ->
            DeliveryRequestItem(order, repository.getRestaurant(order.restaurantId))
        }
        _historyState.value = DeliveryHistoryUiState(
            isLoading = false,
            items = enriched,
            hasMore = CourierHistoryHelper.hasMoreHistory(allCompletedOrders, visibleHistoryLimit),
            errorMessage = null,
        )
    }

    fun clearFeedback() {
        _requestsState.value = _requestsState.value.copy(
            errorMessage = null,
            feedbackMessage = null,
        )
        _activeState.value = _activeState.value.copy(
            errorMessage = null,
            statusFeedback = null,
        )
    }

    fun confirmPickup(order: Order) {
        performTransition(order, OrderStatus.PICKED_UP)
    }

    fun completeDelivery(order: Order) {
        stopLocationSharing()
        performTransition(order, OrderStatus.DELIVERED)
    }

    fun startLocationSharing(order: Order) {
        if (!CourierTrackingHelper.isEligibleForLocationTracking(boundProfile, order)) {
            _activeState.value = _activeState.value.copy(
                errorMessage = getApplication<Application>().getString(R.string.error_tracking_ineligible),
            )
            return
        }
        CourierLocationService.start(getApplication(), order.id)
    }

    fun stopLocationSharing() {
        CourierLocationService.stop(getApplication())
    }

    private fun performTransition(order: Order, targetStatus: OrderStatus) {
        when (val precheck = CourierTrackingHelper.canTransitionOrder(boundProfile, order, targetStatus)) {
            is TransitionPrecheckResult.Rejected -> {
                _activeState.value = _activeState.value.copy(
                    errorMessage = mapTransitionError(precheck.reason, null),
                )
                return
            }
            TransitionPrecheckResult.Allowed -> Unit
        }

        if (_activeState.value.isTransitioning) return

        viewModelScope.launch {
            _activeState.value = _activeState.value.copy(
                isTransitioning = true,
                errorMessage = null,
                statusFeedback = null,
            )
            when (val res = repository.transitionOrderStatus(order.id, targetStatus)) {
                is TransitionOrderResult.Success -> {
                    val msg = if (targetStatus == OrderStatus.PICKED_UP) {
                        getApplication<Application>().getString(R.string.msg_pickup_confirmed)
                    } else {
                        stopLocationSharing()
                        getApplication<Application>().getString(R.string.msg_delivery_completed)
                    }
                    _activeState.value = _activeState.value.copy(
                        isTransitioning = false,
                        statusFeedback = msg,
                    )
                }
                is TransitionOrderResult.Rejected -> {
                    _activeState.value = _activeState.value.copy(
                        isTransitioning = false,
                        errorMessage = mapTransitionError(res.reason, res.rawMessage),
                    )
                }
            }
        }
    }

    private fun mapTransitionError(reason: TransitionRejectionReason, raw: String?): String {
        val ctx = getApplication<Application>()
        return when (reason) {
            TransitionRejectionReason.NOT_AUTHORIZED_COURIER ->
                ctx.getString(R.string.error_role_not_courier)
            TransitionRejectionReason.NOT_ASSIGNED_TO_COURIER ->
                ctx.getString(R.string.error_not_assigned_courier)
            TransitionRejectionReason.ORDER_MISSING ->
                ctx.getString(R.string.error_order_missing)
            TransitionRejectionReason.DUPLICATE_TRANSITION ->
                ctx.getString(R.string.error_duplicate_transition)
            TransitionRejectionReason.INVALID_TRANSITION ->
                raw ?: ctx.getString(R.string.error_invalid_transition)
        }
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

    fun submitSupportCase(subject: String, message: String, onDone: (Result<String>) -> Unit = {}) {
        viewModelScope.launch {
            onDone(repository.submitSupportCase(subject, message))
        }
    }
}

