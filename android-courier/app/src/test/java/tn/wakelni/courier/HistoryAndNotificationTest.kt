package tn.wakelni.courier

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.model.UserRole
import tn.wakelni.courier.util.CourierDeepLinkTab
import tn.wakelni.courier.util.CourierHistoryHelper
import tn.wakelni.courier.util.CourierNotificationEvent
import tn.wakelni.courier.util.CourierNotificationHelper
import tn.wakelni.courier.util.NotificationDeduplicator

class HistoryAndNotificationTest {

    @Test
    fun filterCompletedHistory_onlyIncludesDeliveredOrdersOwnedByCourier() {
        val deliveredOld = Order(
            id = "d-old",
            courierId = "courier-1",
            status = OrderStatus.DELIVERED.name,
            updatedAt = Timestamp(1000, 0),
        )
        val deliveredNew = Order(
            id = "d-new",
            courierId = "courier-1",
            status = OrderStatus.DELIVERED.name,
            updatedAt = Timestamp(2000, 0),
        )
        val stillActive = Order(
            id = "picked",
            courierId = "courier-1",
            status = OrderStatus.PICKED_UP.name,
        )
        val cancelled = Order(
            id = "cancelled",
            courierId = "courier-1",
            status = OrderStatus.CANCELLED.name,
        )
        val otherCourier = Order(
            id = "other",
            courierId = "courier-2",
            status = OrderStatus.DELIVERED.name,
        )

        val history = CourierHistoryHelper.filterCompletedHistory(
            listOf(deliveredOld, stillActive, cancelled, otherCourier, deliveredNew),
            courierUid = "courier-1",
        )
        assertEquals(listOf("d-new", "d-old"), history.map { it.id })
        assertTrue(CourierHistoryHelper.filterCompletedHistory(listOf(deliveredNew), "").isEmpty())
    }

    @Test
    fun paginateHistory_handlesPagesAndEmptyState() {
        val empty = emptyList<Order>()
        assertTrue(CourierHistoryHelper.paginateHistory(empty, 20).isEmpty())
        assertFalse(CourierHistoryHelper.hasMoreHistory(empty, 20))

        val orders = (1..25).map { idx ->
            Order(id = "o-$idx", courierId = "c1", status = OrderStatus.DELIVERED.name)
        }
        val firstPage = CourierHistoryHelper.paginateHistory(orders, 20)
        assertEquals(20, firstPage.size)
        assertTrue(CourierHistoryHelper.hasMoreHistory(orders, 20))

        val secondPage = CourierHistoryHelper.paginateHistory(orders, 40)
        assertEquals(25, secondPage.size)
        assertFalse(CourierHistoryHelper.hasMoreHistory(orders, 40))
    }

    @Test
    fun notificationDeduplicator_blocksDuplicateEventsUntilCleared() {
        val dedup = NotificationDeduplicator()
        assertTrue(dedup.shouldEmit(CourierNotificationEvent.NEW_REQUEST, "o1", "READY"))
        assertFalse(dedup.shouldEmit(CourierNotificationEvent.NEW_REQUEST, "o1", "READY"))
        assertTrue(dedup.shouldEmit(CourierNotificationEvent.ASSIGNED_UPDATED, "o1", "PICKED_UP"))
        assertFalse(dedup.shouldEmit(CourierNotificationEvent.ASSIGNED_UPDATED, "o1", "PICKED_UP"))

        dedup.clear()
        assertTrue(dedup.shouldEmit(CourierNotificationEvent.NEW_REQUEST, "o1", "READY"))
    }

    @Test
    fun resolveDeepLink_routesTabsAndOrderIdsSafely() {
        val active = CourierNotificationHelper.resolveDeepLink("ACTIVE", "order-123")
        assertEquals(CourierDeepLinkTab.ACTIVE, active.tab)
        assertEquals("order-123", active.orderId)

        val history = CourierNotificationHelper.resolveDeepLink("HISTORY", "order-123")
        assertEquals(CourierDeepLinkTab.HISTORY, history.tab)

        val fallback = CourierNotificationHelper.resolveDeepLink(null, null)
        assertEquals(CourierDeepLinkTab.REQUESTS, fallback.tab)
        assertEquals(null, fallback.orderId)
    }

    @Test
    fun canRegisterFcmToken_allowsOnlyMatchingActiveNonSuspendedCourier() {
        val activeCourier = UserProfile(
            id = "c1",
            role = UserRole.COURIER.name,
            suspended = false,
        )
        assertTrue(CourierNotificationHelper.canRegisterFcmToken(activeCourier, "c1"))
        assertFalse(CourierNotificationHelper.canRegisterFcmToken(activeCourier, "other-uid"))
        assertFalse(CourierNotificationHelper.canRegisterFcmToken(activeCourier.copy(suspended = true), "c1"))
        assertFalse(
            CourierNotificationHelper.canRegisterFcmToken(
                activeCourier.copy(role = UserRole.CLIENT.name),
                "c1",
            ),
        )
        assertFalse(CourierNotificationHelper.canRegisterFcmToken(null, "c1"))
        assertFalse(CourierNotificationHelper.canRegisterFcmToken(activeCourier, null))
    }
}

