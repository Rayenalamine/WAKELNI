package tn.wakelni.client

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.DeliverySettings
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.repository.OrderSubmitter
import tn.wakelni.client.ui.viewmodel.AddressSelector
import tn.wakelni.client.ui.viewmodel.CartItem
import tn.wakelni.client.ui.viewmodel.CheckoutCoordinator
import tn.wakelni.client.util.OrderDraftResult
import tn.wakelni.client.util.OrderPayloadBuilder
import tn.wakelni.client.util.OrderValidationError
import tn.wakelni.client.util.Pricing
import tn.wakelni.client.util.Validation

class AddressAndCheckoutTest {

    private val client = UserProfile(
        id = "client1",
        name = "Abdelkader",
        email = "abdelkader@wakelni.tn",
        phone = "20111222",
    )
    private val addr1 = Address(
        id = "a1",
        label = "Home",
        street = "Av Habib Bourguiba",
        city = "Houmt Souk",
        location = GeoLocation(33.88, 10.86),
    )
    private val addr2 = Address(
        id = "a2",
        label = "Work",
        street = "Zone Touristique",
        city = "Midoun",
        location = GeoLocation(33.82, 10.99),
    )
    private val brik = MenuItem(id = "m1", name = "Brik", price = 4.5, category = "Starters", available = true)
    private val unavailableItem = MenuItem(id = "m2", name = "Fish", price = 22.0, category = "Mains", available = false)

    @Test
    fun addressValidation_andModelDefaults() {
        val defaultAddr = Address()
        assertEquals("", defaultAddr.label)
        assertEquals(0.0, defaultAddr.location.lat, 0.0)

        assertTrue(Validation.isValidAddressFields("Home", "Rue 1", "Djerba"))
        assertFalse(Validation.isValidAddressFields("", "Rue 1", "Djerba"))
        assertTrue(Validation.isValidLatitude(33.88))
        assertFalse(Validation.isValidLatitude(91.0))
        assertTrue(Validation.isValidLongitude(10.86))
        assertFalse(Validation.isValidLongitude(-181.0))
    }

    @Test
    fun addressSelector_resolvesDefaultOrFirst() {
        assertNull(AddressSelector.resolveSelectedId(emptyList(), "a1"))
        assertEquals("a2", AddressSelector.resolveSelectedId(listOf(addr1, addr2), "a2"))
        assertEquals("a1", AddressSelector.resolveSelectedId(listOf(addr1, addr2), "missing"))
        assertEquals("a1", AddressSelector.resolveSelectedId(listOf(addr1, addr2), null))
    }

    @Test
    fun pricing_roundsDeliveryFeeToNearestTenth() {
        // 2.0 + 0.5 * 5.0 = 4.5
        assertEquals(4.5, Pricing.calculateDeliveryFee(2.0, 0.5, 5.0), 0.0001)
        // 2.0 + 0.33 * 1.0 = 2.33 -> 2.3
        assertEquals(2.3, Pricing.calculateDeliveryFee(2.0, 0.33, 1.0), 0.0001)
    }

    @Test
    fun orderPayloadBuilder_rejectsEmptyCartInactiveRestaurantAndUnavailableItem() {
        val settings = DeliverySettings(baseFee = 2.0, pricePerKm = 0.5)
        val menuMap = mapOf("m1" to brik, "m2" to unavailableItem)

        val emptyRes = OrderPayloadBuilder.buildDraft(
            client, "r1", true, GeoLocation(33.88, 10.86),
            emptyList(), menuMap, addr1, settings,
        )
        assertEquals(OrderDraftResult.Invalid(OrderValidationError.EMPTY_CART), emptyRes)

        val inactiveRes = OrderPayloadBuilder.buildDraft(
            client, "r1", false, GeoLocation(33.88, 10.86),
            listOf(CartItem(brik, 1)), menuMap, addr1, settings,
        )
        assertEquals(OrderDraftResult.Invalid(OrderValidationError.RESTAURANT_INACTIVE), inactiveRes)

        val unavailRes = OrderPayloadBuilder.buildDraft(
            client, "r1", true, GeoLocation(33.88, 10.86),
            listOf(CartItem(unavailableItem.copy(available = true), 1)), menuMap, addr1, settings,
        )
        assertEquals(OrderDraftResult.Invalid(OrderValidationError.UNAVAILABLE_ITEMS), unavailRes)
    }

    @Test
    fun orderPayloadBuilder_mapsValidOrderDraft() {
        val settings = DeliverySettings(baseFee = 2.0, pricePerKm = 0.5)
        val menuMap = mapOf("m1" to brik)

        val res = OrderPayloadBuilder.buildDraft(
            client, "r1", true, GeoLocation(33.88, 10.86),
            listOf(CartItem(brik, 2)), menuMap, addr1, settings,
        )
        assertTrue(res is OrderDraftResult.Valid)
        val draft = (res as OrderDraftResult.Valid).draft
        assertEquals("client1", draft.clientId)
        assertEquals("Abdelkader", draft.clientName)
        assertEquals("20111222", draft.clientPhone)
        assertEquals("CASH", draft.paymentMethod)
        assertEquals(OrderStatus.PLACED.name, draft.status)
        assertEquals(9.0, draft.subtotal, 0.0001)
        assertEquals(2.0, draft.deliveryFee, 0.0001)
        assertEquals(11.0, draft.total, 0.0001)
    }

    @Test
    fun checkoutCoordinator_preventsDuplicateSubmission() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        var submitCount = 0

        val fakeSubmitter = object : OrderSubmitter {
            override suspend fun fetchDeliverySettings() = Result.success(DeliverySettings(2.0, 0.5))
            override suspend fun submitOrder(
                client: UserProfile,
                restaurantId: String,
                cartItems: List<CartItem>,
                deliveryAddress: Address,
                discountAmount: Double,
                promoCode: String?,
            ): Result<String> {
                submitCount += 1
                gate.await()
                return Result.success("order_123")
            }
        }

        val coordinator = CheckoutCoordinator(fakeSubmitter)
        val first = async {
            coordinator.placeOrder(client, "r1", listOf(CartItem(brik, 1)), addr1) {}
        }
        // Yield until first enters submitOrder
        while (submitCount == 0) {
            kotlinx.coroutines.yield()
        }
        // Second call while isSubmitting == true must be ignored
        coordinator.placeOrder(client, "r1", listOf(CartItem(brik, 1)), addr1) {}
        assertEquals(1, submitCount)

        gate.complete(Unit)
        first.await()
        assertEquals("order_123", coordinator.uiState.value.placedOrderId)
    }
}

