package tn.wakelni.client.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderTracking
import tn.wakelni.client.data.repository.OrderRepository
import tn.wakelni.client.service.OrderStatusNotifier
import tn.wakelni.client.util.OrderTimelineHelper

data class OrdersListUiState(
    val isLoading: Boolean = false,
    val orders: List<Order> = emptyList(),
    val errorMessage: String? = null,
)

data class OrderDetailUiState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val tracking: OrderTracking? = null,
    val isCancelling: Boolean = false,
    val errorMessage: String? = null,
)

class OrdersViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OrderRepository(application.applicationContext)

    private val _listState = MutableStateFlow(OrdersListUiState())
    val listState: StateFlow<OrdersListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(OrderDetailUiState())
    val detailState: StateFlow<OrderDetailUiState> = _detailState.asStateFlow()

    private var activeUid: String? = null
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var trackingJob: Job? = null
    private var lastKnownStatuses: Map<String, String> = emptyMap()
    private var initialListLoaded = false

    fun bindUser(uid: String?) {
        if (uid == activeUid) return
        activeUid = uid
        listJob?.cancel()
        detailJob?.cancel()
        trackingJob?.cancel()
        lastKnownStatuses = emptyMap()
        initialListLoaded = false

        if (uid == null) {
            _listState.value = OrdersListUiState()
            _detailState.value = OrderDetailUiState()
            return
        }

        _listState.value = OrdersListUiState(isLoading = true)
        listJob = viewModelScope.launch {
            repository.observeClientOrders(uid).collect { result ->
                result.fold(
                    onSuccess = { orders ->
                        if (initialListLoaded) {
                            orders.forEach { order ->
                                val prev = lastKnownStatuses[order.id]
                                if (prev != null && prev != order.status) {
                                    OrderStatusNotifier.notifyStatusChange(
                                        getApplication(),
                                        order.id,
                                        order.status,
                                    )
                                }
                            }
                        } else {
                            initialListLoaded = true
                        }
                        lastKnownStatuses = orders.associate { it.id to it.status }

                        _listState.value = OrdersListUiState(
                            isLoading = false,
                            orders = orders,
                            errorMessage = null,
                        )
                    },
                    onFailure = { err ->
                        _listState.value = OrdersListUiState(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load orders",
                        )
                    },
                )
            }
        }
    }

    fun observeOrderDetail(orderId: String) {
        val uid = activeUid ?: return
        detailJob?.cancel()
        trackingJob?.cancel()
        _detailState.value = OrderDetailUiState(isLoading = true)

        detailJob = viewModelScope.launch {
            repository.observeOrder(orderId, uid).collect { result ->
                result.fold(
                    onSuccess = { order ->
                        _detailState.value = _detailState.value.copy(
                            isLoading = false,
                            order = order,
                            errorMessage = null,
                        )
                        if (OrderTimelineHelper.shouldObserveTracking(order)) {
                            startTracking(orderId)
                        } else {
                            trackingJob?.cancel()
                            _detailState.value = _detailState.value.copy(tracking = null)
                        }
                    },
                    onFailure = { err ->
                        _detailState.value = _detailState.value.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load order",
                        )
                    },
                )
            }
        }
    }

    private fun startTracking(orderId: String) {
        if (trackingJob?.isActive == true) return
        trackingJob = viewModelScope.launch {
            repository.observeOrderTracking(orderId).collect { result ->
                result.onSuccess { tracking ->
                    _detailState.value = _detailState.value.copy(tracking = tracking)
                }
            }
        }
    }

    fun cancelOrder(orderId: String) {
        val uid = activeUid ?: return
        if (_detailState.value.isCancelling) return

        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isCancelling = true, errorMessage = null)
            repository.cancelOrder(orderId, uid).onFailure { err ->
                _detailState.value = _detailState.value.copy(
                    errorMessage = err.localizedMessage ?: "Failed to cancel order",
                )
            }
            _detailState.value = _detailState.value.copy(isCancelling = false)
        }
    }
}

