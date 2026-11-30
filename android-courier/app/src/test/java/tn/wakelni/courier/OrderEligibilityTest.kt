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
import tn.wakelni.courier.util.ClaimPrecheckResult
import tn.wakelni.courier.util.ClaimRejectionReason
import tn.wakelni.courier.util.OrderEligibilityHelper

class OrderEligibilityTest {

    private val activeCourier = UserProfile(
        id = "courier-1",
        role = UserRole.COURIER.name,
        suspended = false,
        isAvailable = true,
    )

    @Test
    fun parseStatus_mapsAllExactStatusesAndFallsBackSafely() {
        OrderStatus.entries.forEach { expected ->
            assertEquals(expected, OrderEligibilityHelper.parseStatus(expected.name))
        }
        assertEquals(OrderStatus.PLACED, OrderEligibilityHelper.parseStatus("UNKNOWN"))
    }

    @Test
    fun filterAvailableRequests_onlyIncludesReadyUnassignedAndUndismissedOrders() {
        val eligibleNew = Order(
            id = "o-ready-new",
            status = OrderStatus.READY.name,
            courierId = null,
            createdAt = Timestamp(2000, 0),
        )
        val eligibleOld = Order(
            id = "o-ready-old",
            status = OrderStatus.READY.name,
            courierId = null,
            createdAt = Timestamp(1000, 0),
        )
        val alreadyClaimed = Order(
            id = "o-claimed",
            status = OrderStatus.READY.name,
            courierId = "courier-2",
        )
        val preparing = Order(
            id = "o-preparing",
            status = OrderStatus.PREPARING.name,
            courierId = null,
        )
        val dismissed = Order(
            id = "o-dismissed",
            status = OrderStatus.READY.name,
            courierId = null,
        )

        val filtered = OrderEligibilityHelper.filterAvailableRequests(
            listOf(eligibleOld, alreadyClaimed, preparing, dismissed, eligibleNew),
            dismissedOrderIds = setOf("o-dismissed"),
        )
        assertEquals(listOf("o-ready-new", "o-ready-old"), filtered.map { it.id })
    }

    @Test
    fun canAttemptClaim_rejectsNonCourierOrSuspendedCourier() {
        val readyOrder = Order(id = "o1", status = OrderStatus.READY.name, courierId = null)

        val clientProfile = UserProfile(id = "u1", role = UserRole.CLIENT.name, suspended = false)
        val clientCheck = OrderEligibilityHelper.canAttemptClaim(clientProfile, readyOrder)
        assertEquals(
            ClaimPrecheckResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER),
            clientCheck,
        )

        val suspendedCourier = activeCourier.copy(suspended = true)
        val suspendedCheck = OrderEligibilityHelper.canAttemptClaim(suspendedCourier, readyOrder)
        assertEquals(
            ClaimPrecheckResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER),
            suspendedCheck,
        )
    }

    @Test
    fun canAttemptClaim_rejectsAlreadyAssignedOrNonReadyOrders() {
        val claimedOrder = Order(id = "o1", status = OrderStatus.READY.name, courierId = "courier-2")
        assertEquals(
            ClaimPrecheckResult.Rejected(ClaimRejectionReason.ALREADY_ASSIGNED),
            OrderEligibilityHelper.canAttemptClaim(activeCourier, claimedOrder),
        )

        val preparingOrder = Order(id = "o2", status = OrderStatus.PREPARING.name, courierId = null)
        assertEquals(
            ClaimPrecheckResult.Rejected(ClaimRejectionReason.ORDER_NOT_READY),
            OrderEligibilityHelper.canAttemptClaim(activeCourier, preparingOrder),
        )

        val readyOrder = Order(id = "o3", status = OrderStatus.READY.name, courierId = null)
        assertEquals(
            ClaimPrecheckResult.Eligible,
            OrderEligibilityHelper.canAttemptClaim(activeCourier, readyOrder),
        )
    }

    @Test
    fun filterActiveAssignedOrders_enforcesCourierOwnershipAndActiveStatus() {
        val mineReady = Order(
            id = "mine-ready",
            courierId = "courier-1",
            status = OrderStatus.READY.name,
            updatedAt = Timestamp(1000, 0),
        )
        val minePickedUp = Order(
            id = "mine-picked",
            courierId = "courier-1",
            status = OrderStatus.PICKED_UP.name,
            updatedAt = Timestamp(2000, 0),
        )
        val mineDelivered = Order(
            id = "mine-delivered",
            courierId = "courier-1",
            status = OrderStatus.DELIVERED.name,
        )
        val otherCourier = Order(
            id = "other",
            courierId = "courier-2",
            status = OrderStatus.PICKED_UP.name,
        )

        val active = OrderEligibilityHelper.filterActiveAssignedOrders(
            listOf(mineReady, mineDelivered, otherCourier, minePickedUp),
            courierUid = "courier-1",
        )
        assertEquals(listOf("mine-picked", "mine-ready"), active.map { it.id })
        assertTrue(OrderEligibilityHelper.isOwnedByCourier(mineReady, "courier-1"))
        assertFalse(OrderEligibilityHelper.isOwnedByCourier(otherCourier, "courier-1"))
        assertTrue(OrderEligibilityHelper.isTerminalOrderStatus(OrderStatus.CANCELLED))
        assertTrue(OrderEligibilityHelper.isTerminalOrderStatus(OrderStatus.DELIVERED))
        assertFalse(OrderEligibilityHelper.isTerminalOrderStatus(OrderStatus.PICKED_UP))
    }
}

