package tn.wakelni.client

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.OrderTracking
import tn.wakelni.client.util.OrderTimelineHelper

class OrderTrackingTest {
    @Test
    fun parseStatus_mapsAllExactFirestoreStatusesAndFallsBackSafely() {
        OrderStatus.entries.forEach { expected ->
            assertEquals(expected, OrderTimelineHelper.parseStatus(expected.name))
        }
        assertEquals(OrderStatus.PLACED, OrderTimelineHelper.parseStatus("UNKNOWN_STATE"))
    }

    @Test
    fun buildTimeline_progressesThroughStandardFlow() {
        val preparingSteps = OrderTimelineHelper.buildTimeline(OrderStatus.PREPARING)
        assertEquals(6, preparingSteps.size)
        assertTrue(preparingSteps[0].isCompleted)
        assertFalse(preparingSteps[0].isCurrent)
        assertTrue(preparingSteps[1].isCompleted)
        assertTrue(preparingSteps[2].isCompleted)
        assertTrue(preparingSteps[2].isCurrent)
        assertEquals(OrderStatus.PREPARING, preparingSteps[2].status)
        assertFalse(preparingSteps[3].isCompleted)
        assertFalse(preparingSteps[5].isCompleted)

        val deliveredSteps = OrderTimelineHelper.buildTimeline(OrderStatus.DELIVERED)
        assertTrue(deliveredSteps.all { it.isCompleted })
        assertTrue(deliveredSteps.last().isCurrent)
    }

    @Test
    fun buildTimeline_handlesCancelledAndRejectedTerminalStates() {
        val cancelled = OrderTimelineHelper.buildTimeline(OrderStatus.CANCELLED)
        assertEquals(2, cancelled.size)
        assertEquals(OrderStatus.PLACED, cancelled[0].status)
        assertEquals(OrderStatus.CANCELLED, cancelled[1].status)
        assertTrue(cancelled[1].isCurrent)

        val rejected = OrderTimelineHelper.buildTimeline(OrderStatus.REJECTED)
        assertEquals(2, rejected.size)
        assertEquals(OrderStatus.REJECTED, rejected[1].status)
        assertTrue(rejected[1].isCurrent)
    }

    @Test
    fun canClientCancel_onlyAllowsPlacedOrders() {
        assertTrue(OrderTimelineHelper.canClientCancel(OrderStatus.PLACED))
        OrderStatus.entries
            .filter { it != OrderStatus.PLACED }
            .forEach { status ->
                assertFalse("Should not cancel $status", OrderTimelineHelper.canClientCancel(status))
            }
    }

    @Test
    fun shouldObserveTracking_checksCourierOrReadyPickedUpState() {
        assertFalse(OrderTimelineHelper.shouldObserveTracking(null))
        assertFalse(OrderTimelineHelper.shouldObserveTracking(Order(id = "o1", status = "PLACED")))
        assertTrue(
            OrderTimelineHelper.shouldObserveTracking(
                Order(id = "o2", status = "ACCEPTED", courierId = "courier-1"),
            ),
        )
        assertTrue(OrderTimelineHelper.shouldObserveTracking(Order(id = "o3", status = "READY")))
        assertTrue(OrderTimelineHelper.shouldObserveTracking(Order(id = "o4", status = "PICKED_UP")))
    }

    @Test
    fun isValidTrackingLocation_validatesCoordinates() {
        assertFalse(OrderTimelineHelper.isValidTrackingLocation(null))
        assertTrue(
            OrderTimelineHelper.isValidTrackingLocation(
                OrderTracking(lat = 36.8065, lng = 10.1815),
            ),
        )
        assertFalse(
            OrderTimelineHelper.isValidTrackingLocation(
                OrderTracking(lat = 95.0, lng = 10.1815),
            ),
        )
        assertFalse(
            OrderTimelineHelper.isValidTrackingLocation(
                OrderTracking(lat = 36.8065, lng = -181.0),
            ),
        )
    }

    @Test
    fun filterOwnedOrders_filtersByClientIdAndSortsNewestFirst() {
        val older = Order(
            id = "old",
            clientId = "client-a",
            createdAt = Timestamp(1000, 0),
        )
        val newer = Order(
            id = "new",
            clientId = "client-a",
            createdAt = Timestamp(2000, 0),
        )
        val otherClient = Order(
            id = "other",
            clientId = "client-b",
            createdAt = Timestamp(3000, 0),
        )

        val result = OrderTimelineHelper.filterOwnedOrders(
            listOf(older, otherClient, newer),
            clientUid = "client-a",
        )
        assertEquals(listOf("new", "old"), result.map { it.id })
    }
}

