package tn.wakelni.courier.util

import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.UserProfile

enum class TransitionRejectionReason {
    NOT_AUTHORIZED_COURIER,
    NOT_ASSIGNED_TO_COURIER,
    ORDER_MISSING,
    INVALID_TRANSITION,
    DUPLICATE_TRANSITION,
}

sealed class TransitionPrecheckResult {
    data object Allowed : TransitionPrecheckResult()
    data class Rejected(val reason: TransitionRejectionReason) : TransitionPrecheckResult()
}

/**
 * Pure Kotlin helpers for courier order status transitions (READY -> PICKED_UP -> DELIVERED)
 * and live GPS tracking eligibility and payload validation.
 */
object CourierTrackingHelper {

    fun allowedNextStatus(current: OrderStatus): OrderStatus? = when (current) {
        OrderStatus.READY -> OrderStatus.PICKED_UP
        OrderStatus.PICKED_UP -> OrderStatus.DELIVERED
        else -> null
    }

    fun canTransitionOrder(
        profile: UserProfile?,
        order: Order?,
        targetStatus: OrderStatus,
    ): TransitionPrecheckResult {
        if (CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized) {
            return TransitionPrecheckResult.Rejected(TransitionRejectionReason.NOT_AUTHORIZED_COURIER)
        }
        if (order == null || order.id.isBlank()) {
            return TransitionPrecheckResult.Rejected(TransitionRejectionReason.ORDER_MISSING)
        }
        if (profile == null || order.courierId != profile.id) {
            return TransitionPrecheckResult.Rejected(TransitionRejectionReason.NOT_ASSIGNED_TO_COURIER)
        }
        val current = OrderEligibilityHelper.parseStatus(order.status)
        if (current == targetStatus) {
            return TransitionPrecheckResult.Rejected(TransitionRejectionReason.DUPLICATE_TRANSITION)
        }
        val expectedNext = allowedNextStatus(current)
        if (expectedNext != targetStatus) {
            return TransitionPrecheckResult.Rejected(TransitionRejectionReason.INVALID_TRANSITION)
        }
        return TransitionPrecheckResult.Allowed
    }

    fun isValidCoordinate(lat: Double, lng: Double): Boolean {
        return lat.isFinite() &&
            lng.isFinite() &&
            lat in -90.0..90.0 &&
            lng in -180.0..180.0 &&
            !(lat == 0.0 && lng == 0.0)
    }

    fun isEligibleForLocationTracking(profile: UserProfile?, order: Order?): Boolean {
        if (CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized) {
            return false
        }
        if (profile?.isAvailable != true || order == null || order.id.isBlank()) {
            return false
        }
        if (order.courierId != profile.id) {
            return false
        }
        val status = OrderEligibilityHelper.parseStatus(order.status)
        return status == OrderStatus.READY || status == OrderStatus.PICKED_UP
    }

    fun shouldStopTracking(order: Order?): Boolean {
        if (order == null) return true
        val status = OrderEligibilityHelper.parseStatus(order.status)
        return OrderEligibilityHelper.isTerminalOrderStatus(status)
    }

    fun buildTrackingPayload(courierUid: String, lat: Double, lng: Double): Map<String, Any>? {
        if (courierUid.isBlank() || !isValidCoordinate(lat, lng)) return null
        return mapOf(
            "courierId" to courierUid,
            "lat" to lat,
            "lng" to lng,
        )
    }
}

