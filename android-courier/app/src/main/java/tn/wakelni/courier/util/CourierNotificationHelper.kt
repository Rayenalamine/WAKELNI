package tn.wakelni.courier.util

import tn.wakelni.courier.data.model.UserProfile

enum class CourierDeepLinkTab {
    REQUESTS,
    ACTIVE,
    HISTORY,
    PROFILE,
}

enum class CourierNotificationEvent {
    NEW_REQUEST,
    ASSIGNED_UPDATED,
    ORDER_CANCELLED_OR_REASSIGNED,
}

data class NotificationRoute(
    val tab: CourierDeepLinkTab,
    val orderId: String? = null,
)

/**
 * Pure Kotlin helpers for notification deduplication, deep-link routing,
 * and FCM token registration eligibility.
 */
object CourierNotificationHelper {

    fun canRegisterFcmToken(profile: UserProfile?, authenticatedUid: String?): Boolean {
        if (authenticatedUid.isNullOrBlank() || profile == null) return false
        if (profile.id != authenticatedUid) return false
        return CourierAuthValidator.validateCourierProfile(profile) is CourierAuthCheckResult.Authorized
    }

    fun resolveDeepLink(tabName: String?, orderId: String?): NotificationRoute {
        val tab = when (tabName?.uppercase()) {
            CourierDeepLinkTab.REQUESTS.name -> CourierDeepLinkTab.REQUESTS
            CourierDeepLinkTab.ACTIVE.name -> CourierDeepLinkTab.ACTIVE
            CourierDeepLinkTab.HISTORY.name -> CourierDeepLinkTab.HISTORY
            CourierDeepLinkTab.PROFILE.name -> CourierDeepLinkTab.PROFILE
            else -> if (!orderId.isNullOrBlank()) CourierDeepLinkTab.ACTIVE else CourierDeepLinkTab.REQUESTS
        }
        return NotificationRoute(tab = tab, orderId = orderId?.takeIf { it.isNotBlank() })
    }
}

/**
 * Prevents duplicate local/push notifications when Firestore listeners reconnect
 * or re-emit identical order states.
 */
class NotificationDeduplicator(private val maxEntries: Int = 200) {
    private val seenKeys = LinkedHashSet<String>()

    @Synchronized
    fun shouldEmit(event: CourierNotificationEvent, orderId: String, stateTag: String): Boolean {
        if (orderId.isBlank()) return false
        val key = "${event.name}:$orderId:$stateTag"
        if (seenKeys.contains(key)) return false
        if (seenKeys.size >= maxEntries) {
            val first = seenKeys.firstOrNull()
            if (first != null) seenKeys.remove(first)
        }
        seenKeys.add(key)
        return true
    }

    @Synchronized
    fun clear() {
        seenKeys.clear()
    }
}

