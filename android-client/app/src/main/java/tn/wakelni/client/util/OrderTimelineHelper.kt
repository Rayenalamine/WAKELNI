package tn.wakelni.client.util

import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.OrderTracking

data class TimelineStep(
    val status: OrderStatus,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
)

/**
 * Pure Kotlin helpers for order status mapping, progress timeline, ownership filtering,
 * and tracking coordinate validation.
 */
object OrderTimelineHelper {
    val STANDARD_FLOW: List<OrderStatus> = listOf(
        OrderStatus.PLACED,
        OrderStatus.ACCEPTED,
        OrderStatus.PREPARING,
        OrderStatus.READY,
        OrderStatus.PICKED_UP,
        OrderStatus.DELIVERED,
    )

    fun parseStatus(raw: String): OrderStatus =
        OrderStatus.entries.firstOrNull { it.name == raw } ?: OrderStatus.PLACED

    fun canClientCancel(status: OrderStatus): Boolean = status == OrderStatus.PLACED

    fun isTerminalCancelledOrRejected(status: OrderStatus): Boolean =
        status == OrderStatus.CANCELLED || status == OrderStatus.REJECTED

    fun shouldObserveTracking(order: Order?): Boolean {
        if (order == null) return false
        val st = parseStatus(order.status)
        return !order.courierId.isNullOrBlank() || st == OrderStatus.READY || st == OrderStatus.PICKED_UP
    }

    fun isValidTrackingLocation(tracking: OrderTracking?): Boolean {
        if (tracking == null) return false
        return Validation.isValidLatitude(tracking.lat) && Validation.isValidLongitude(tracking.lng)
    }

    fun filterOwnedOrders(orders: List<Order>, clientUid: String): List<Order> {
        return orders
            .filter { it.clientId == clientUid }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    fun buildTimeline(currentStatus: OrderStatus): List<TimelineStep> {
        if (isTerminalCancelledOrRejected(currentStatus)) {
            return listOf(
                TimelineStep(OrderStatus.PLACED, isCompleted = true, isCurrent = false),
                TimelineStep(currentStatus, isCompleted = true, isCurrent = true),
            )
        }

        val currentIdx = STANDARD_FLOW.indexOf(currentStatus).coerceAtLeast(0)
        return STANDARD_FLOW.mapIndexed { idx, stepStatus ->
            TimelineStep(
                status = stepStatus,
                isCompleted = idx <= currentIdx,
                isCurrent = idx == currentIdx,
            )
        }
    }
}

