package tn.wakelni.courier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.model.UserRole
import tn.wakelni.courier.util.CourierTrackingHelper
import tn.wakelni.courier.util.TransitionPrecheckResult
import tn.wakelni.courier.util.TransitionRejectionReason

class OrderTrackingLifecycleTest {

    private val activeCourier = UserProfile(
        id = "courier-1",
        role = UserRole.COURIER.name,
        suspended = false,
        isAvailable = true,
    )

    @Test
    fun allowedNextStatus_enforcesExactCourierLifecycle() {
        assertEquals(OrderStatus.PICKED_UP, CourierTrackingHelper.allowedNextStatus(OrderStatus.READY))
        assertEquals(OrderStatus.DELIVERED, CourierTrackingHelper.allowedNextStatus(OrderStatus.PICKED_UP))
        assertNull(CourierTrackingHelper.allowedNextStatus(OrderStatus.PLACED))
        assertNull(CourierTrackingHelper.allowedNextStatus(OrderStatus.DELIVERED))
        assertNull(CourierTrackingHelper.allowedNextStatus(OrderStatus.CANCELLED))
    }

    @Test
    fun canTransitionOrder_allowsValidOwnedTransitions() {
        val readyOrder = Order(id = "o1", courierId = "courier-1", status = OrderStatus.READY.name)
        assertEquals(
            TransitionPrecheckResult.Allowed,
            CourierTrackingHelper.canTransitionOrder(activeCourier, readyOrder, OrderStatus.PICKED_UP),
        )

        val pickedUpOrder = readyOrder.copy(status = OrderStatus.PICKED_UP.name)
        assertEquals(
            TransitionPrecheckResult.Allowed,
            CourierTrackingHelper.canTransitionOrder(activeCourier, pickedUpOrder, OrderStatus.DELIVERED),
        )
    }

    @Test
    fun canTransitionOrder_rejectsWrongOwnerDuplicateAndInvalidTransitions() {
        val otherCourierOrder = Order(id = "o1", courierId = "courier-2", status = OrderStatus.READY.name)
        assertEquals(
            TransitionPrecheckResult.Rejected(TransitionRejectionReason.NOT_ASSIGNED_TO_COURIER),
            CourierTrackingHelper.canTransitionOrder(activeCourier, otherCourierOrder, OrderStatus.PICKED_UP),
        )

        val alreadyPickedUp = Order(id = "o1", courierId = "courier-1", status = OrderStatus.PICKED_UP.name)
        assertEquals(
            TransitionPrecheckResult.Rejected(TransitionRejectionReason.DUPLICATE_TRANSITION),
            CourierTrackingHelper.canTransitionOrder(activeCourier, alreadyPickedUp, OrderStatus.PICKED_UP),
        )

        val readyOrder = Order(id = "o1", courierId = "courier-1", status = OrderStatus.READY.name)
        assertEquals(
            TransitionPrecheckResult.Rejected(TransitionRejectionReason.INVALID_TRANSITION),
            CourierTrackingHelper.canTransitionOrder(activeCourier, readyOrder, OrderStatus.DELIVERED),
        )

        val cancelledOrder = Order(id = "o1", courierId = "courier-1", status = OrderStatus.CANCELLED.name)
        assertEquals(
            TransitionPrecheckResult.Rejected(TransitionRejectionReason.INVALID_TRANSITION),
            CourierTrackingHelper.canTransitionOrder(activeCourier, cancelledOrder, OrderStatus.DELIVERED),
        )
    }

    @Test
    fun coordinateAndPayloadValidation_rejectsInvalidOrZeroZeroCoords() {
        assertTrue(CourierTrackingHelper.isValidCoordinate(33.8076, 10.8451))
        assertFalse(CourierTrackingHelper.isValidCoordinate(0.0, 0.0))
        assertFalse(CourierTrackingHelper.isValidCoordinate(91.0, 10.0))
        assertFalse(CourierTrackingHelper.isValidCoordinate(33.8, Double.NaN))

        assertNull(CourierTrackingHelper.buildTrackingPayload("", 33.8, 10.8))
        assertNull(CourierTrackingHelper.buildTrackingPayload("courier-1", 0.0, 0.0))

        val payload = CourierTrackingHelper.buildTrackingPayload("courier-1", 33.8076, 10.8451)
        assertNotNull(payload)
        assertEquals("courier-1", payload!!["courierId"])
        assertEquals(33.8076, payload["lat"])
        assertEquals(10.8451, payload["lng"])
    }

    @Test
    fun trackingEligibilityAndTerminalShutdown_enforceActiveOnlineOwnedDelivery() {
        val activeOrder = Order(id = "o1", courierId = "courier-1", status = OrderStatus.PICKED_UP.name)
        assertTrue(CourierTrackingHelper.isEligibleForLocationTracking(activeCourier, activeOrder))
        assertFalse(CourierTrackingHelper.shouldStopTracking(activeOrder))

        val offlineCourier = activeCourier.copy(isAvailable = false)
        assertFalse(CourierTrackingHelper.isEligibleForLocationTracking(offlineCourier, activeOrder))

        val deliveredOrder = activeOrder.copy(status = OrderStatus.DELIVERED.name)
        assertFalse(CourierTrackingHelper.isEligibleForLocationTracking(activeCourier, deliveredOrder))
        assertTrue(CourierTrackingHelper.shouldStopTracking(deliveredOrder))
        assertTrue(CourierTrackingHelper.shouldStopTracking(null))
    }
}

