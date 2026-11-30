package tn.wakelni.client.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.DeliverySettings
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.OrderItem
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.ui.viewmodel.CartItem

/**
 * Delivery distance, fee, and order payload helpers.
 *
 * SECURITY NOTE: Client-side subtotal, deliveryFee, and total calculations are for UX preview
 * and Cash-on-Delivery order creation under the Firebase Spark plan. Before introducing any
 * financially sensitive operations (such as online payments), authoritative server-side logic
 * (e.g. Cloud Functions) MUST recompute and verify item prices, subtotal, deliveryFee, and total.
 */
object Pricing {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(from: GeoLocation, to: GeoLocation): Double {
        val dLat = Math.toRadians(to.lat - from.lat)
        val dLng = Math.toRadians(to.lng - from.lng)
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val rawKm = EARTH_RADIUS_KM * c
        return (rawKm * 100.0).roundToLong() / 100.0
    }

    /**
     * Matches web/src/services/settingsService.ts:
     * fee = round((baseFee + pricePerKm * distanceKm) * 10) / 10 (nearest 0.100 TND).
     */
    fun calculateDeliveryFee(baseFee: Double, pricePerKm: Double, distanceKm: Double): Double {
        val safeBase = baseFee.coerceAtLeast(0.0)
        val safePerKm = pricePerKm.coerceAtLeast(0.0)
        val safeDist = distanceKm.coerceAtLeast(0.0)
        val raw = safeBase + safePerKm * safeDist
        return (raw * 10.0).roundToLong() / 10.0
    }

    fun roundTnd(amount: Double): Double = (amount * 1000.0).roundToLong() / 1000.0
}

data class OrderDraft(
    val clientId: String,
    val clientName: String,
    val clientPhone: String,
    val restaurantId: String,
    val items: List<OrderItem>,
    val subtotal: Double,
    val deliveryFee: Double,
    val distanceKm: Double,
    val total: Double,
    val deliveryAddress: Address,
    val paymentMethod: String = "CASH",
    val status: String = OrderStatus.PLACED.name,
)

sealed class OrderDraftResult {
    data class Valid(val draft: OrderDraft) : OrderDraftResult()
    data class Invalid(val reason: OrderValidationError) : OrderDraftResult()
}

enum class OrderValidationError {
    EMPTY_CART,
    RESTAURANT_INACTIVE,
    UNAVAILABLE_ITEMS,
    MISSING_ADDRESS,
}

/**
 * Pure order payload builder and validator matching firestore.rules invariants.
 */
object OrderPayloadBuilder {
    fun buildDraft(
        client: UserProfile,
        restaurantId: String,
        restaurantActive: Boolean,
        restaurantLocation: GeoLocation,
        cartItems: List<CartItem>,
        latestMenuById: Map<String, MenuItem>,
        deliveryAddress: Address?,
        settings: DeliverySettings,
    ): OrderDraftResult {
        if (cartItems.isEmpty()) {
            return OrderDraftResult.Invalid(OrderValidationError.EMPTY_CART)
        }
        if (!restaurantActive) {
            return OrderDraftResult.Invalid(OrderValidationError.RESTAURANT_INACTIVE)
        }
        if (deliveryAddress == null || !Validation.isValidAddressFields(
                deliveryAddress.label,
                deliveryAddress.street,
                deliveryAddress.city,
            )
        ) {
            return OrderDraftResult.Invalid(OrderValidationError.MISSING_ADDRESS)
        }

        val orderItems = mutableListOf<OrderItem>()
        for (cartItem in cartItems) {
            val latest = latestMenuById[cartItem.menuItem.id]
            if (latest == null || !latest.available || cartItem.quantity <= 0) {
                return OrderDraftResult.Invalid(OrderValidationError.UNAVAILABLE_ITEMS)
            }
            orderItems += OrderItem(
                menuItemId = latest.id,
                nameSnapshot = latest.name,
                priceSnapshot = latest.price,
                quantity = cartItem.quantity,
            )
        }

        val subtotal = Pricing.roundTnd(orderItems.sumOf { it.priceSnapshot * it.quantity })
        val distanceKm = Pricing.haversineKm(restaurantLocation, deliveryAddress.location)
        val deliveryFee = Pricing.calculateDeliveryFee(settings.baseFee, settings.pricePerKm, distanceKm)
        val total = Pricing.roundTnd(subtotal + deliveryFee)

        return OrderDraftResult.Valid(
            OrderDraft(
                clientId = client.id,
                clientName = client.name,
                clientPhone = client.phone,
                restaurantId = restaurantId,
                items = orderItems,
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                distanceKm = distanceKm,
                total = total,
                deliveryAddress = deliveryAddress,
                paymentMethod = "CASH",
                status = OrderStatus.PLACED.name,
            ),
        )
    }
}

