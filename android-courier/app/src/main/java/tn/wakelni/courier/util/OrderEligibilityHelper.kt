package tn.wakelni.courier.util

import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.UserProfile

enum class ClaimRejectionReason {
    NOT_AUTHORIZED_COURIER,
    ORDER_MISSING,
    ORDER_NOT_READY,
    ALREADY_ASSIGNED,
}

sealed class ClaimPrecheckResult {
    data object Eligible : ClaimPrecheckResult()
    data class Rejected(val reason: ClaimRejectionReason) : ClaimPrecheckResult()
}

/**
 * Pure Kotlin helpers for courier order eligibility, atomic claim prechecks,
 * and active delivery filtering.
 */
object OrderEligibilityHelper {

    fun parseStatus(raw: String): OrderStatus =
        OrderStatus.entries.firstOrNull { it.name == raw } ?: OrderStatus.PLACED

    fun isEligibleForCourierClaim(order: Order, dismissedOrderIds: Set<String> = emptySet()): Boolean {
        return parseStatus(order.status) == OrderStatus.READY &&
            order.courierId.isNullOrBlank() &&
            !dismissedOrderIds.contains(order.id)
    }

    fun filterAvailableRequests(
        orders: List<Order>,
        dismissedOrderIds: Set<String> = emptySet(),
    ): List<Order> {
        return orders
            .filter { isEligibleForCourierClaim(it, dismissedOrderIds) }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    fun canAttemptClaim(profile: UserProfile?, order: Order?): ClaimPrecheckResult {
        if (CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized) {
            return ClaimPrecheckResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER)
        }
        if (order == null || order.id.isBlank()) {
            return ClaimPrecheckResult.Rejected(ClaimRejectionReason.ORDER_MISSING)
        }
        if (!order.courierId.isNullOrBlank()) {
            return ClaimPrecheckResult.Rejected(ClaimRejectionReason.ALREADY_ASSIGNED)
        }
        if (parseStatus(order.status) != OrderStatus.READY) {
            return ClaimPrecheckResult.Rejected(ClaimRejectionReason.ORDER_NOT_READY)
        }
        return ClaimPrecheckResult.Eligible
    }

    fun isOwnedByCourier(order: Order, courierUid: String): Boolean {
        return courierUid.isNotBlank() && order.courierId == courierUid
    }

    fun isActiveDeliveryStatus(status: OrderStatus): Boolean {
        return status == OrderStatus.READY || status == OrderStatus.PICKED_UP
    }

    fun filterActiveAssignedOrders(orders: List<Order>, courierUid: String): List<Order> {
        return orders
            .filter { isOwnedByCourier(it, courierUid) && isActiveDeliveryStatus(parseStatus(it.status)) }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
    }

    fun isTerminalOrderStatus(status: OrderStatus): Boolean {
        return status == OrderStatus.DELIVERED ||
            status == OrderStatus.CANCELLED ||
            status == OrderStatus.REJECTED
    }
}

