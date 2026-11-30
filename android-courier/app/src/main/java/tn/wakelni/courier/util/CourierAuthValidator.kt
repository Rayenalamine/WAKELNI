package tn.wakelni.courier.util

import tn.wakelni.courier.data.model.CourierAvailability
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.model.UserRole

enum class CourierAuthErrorReason {
    FIREBASE_NOT_CONFIGURED,
    PROFILE_MISSING,
    ROLE_NOT_COURIER,
    ACCOUNT_SUSPENDED,
    OTHER,
}

sealed class CourierAuthCheckResult {
    data class Authorized(val profile: UserProfile) : CourierAuthCheckResult()
    data class Rejected(val reason: CourierAuthErrorReason) : CourierAuthCheckResult()
}

/**
 * Pure authorization and state-mapping logic for Wakelni couriers.
 * Enforces COURIER role and non-suspended status before any courier operation.
 */
object CourierAuthValidator {

    fun validateCourierProfile(profile: UserProfile?): CourierAuthCheckResult {
        if (profile == null) {
            return CourierAuthCheckResult.Rejected(CourierAuthErrorReason.PROFILE_MISSING)
        }
        if (profile.role != UserRole.COURIER.name) {
            return CourierAuthCheckResult.Rejected(CourierAuthErrorReason.ROLE_NOT_COURIER)
        }
        if (profile.suspended) {
            return CourierAuthCheckResult.Rejected(CourierAuthErrorReason.ACCOUNT_SUSPENDED)
        }
        return CourierAuthCheckResult.Authorized(profile)
    }

    fun mapAvailability(isAvailable: Boolean?): CourierAvailability {
        return if (isAvailable == true) CourierAvailability.ONLINE else CourierAvailability.OFFLINE
    }

    fun canToggleAvailability(profile: UserProfile?): Boolean {
        return validateCourierProfile(profile) is CourierAuthCheckResult.Authorized
    }
}

