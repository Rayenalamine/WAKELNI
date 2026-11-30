package tn.wakelni.client.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * User roles shared across Wakelni web and mobile apps.
 * Matches web/src/types/models.ts.
 */
enum class UserRole {
    SUPER_ADMIN,
    RESTAURANT_ADMIN,
    CLIENT,
    COURIER,
}

/**
 * Order lifecycle states enforced in UI and firestore.rules.
 */
enum class OrderStatus {
    PLACED,
    ACCEPTED,
    REJECTED,
    CANCELLED,
    PREPARING,
    READY,
    PICKED_UP,
    DELIVERED,
}

data class GeoLocation(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
)

data class Address(
    @DocumentId val id: String = "",
    val label: String = "",
    val street: String = "",
    val city: String = "",
    val location: GeoLocation = GeoLocation(),
)

data class UserProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CLIENT.name,
    val restaurantId: String? = null,
    val suspended: Boolean = false,
    @field:PropertyName("isAvailable")
    @get:PropertyName("isAvailable")
    val isAvailable: Boolean? = null,
    val language: String = "en",
    val createdAt: Timestamp? = null,
)

data class Restaurant(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val address: String = "",
    val location: GeoLocation = GeoLocation(),
    val phone: String = "",
    val openingHours: String = "",
    val imageUrl: String? = null,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
)

data class MenuItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val imageUrl: String? = null,
    val available: Boolean = true,
)

data class OrderItem(
    val menuItemId: String = "",
    val nameSnapshot: String = "",
    val priceSnapshot: Double = 0.0,
    val quantity: Int = 1,
)

data class OrderStatusHistoryEntry(
    val status: String = OrderStatus.PLACED.name,
    val at: Timestamp? = null,
    val by: String = "",
)

data class Order(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val restaurantId: String = "",
    val courierId: String? = null,
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val distanceKm: Double = 0.0,
    val total: Double = 0.0,
    val deliveryAddress: Address = Address(),
    val paymentMethod: String = "CASH",
    val status: String = OrderStatus.PLACED.name,
    val statusHistory: List<OrderStatusHistoryEntry> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class OrderTracking(
    val courierId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val updatedAt: Timestamp? = null,
)

data class DeliverySettings(
    val baseFee: Double = 0.0,
    val pricePerKm: Double = 0.0,
    val currency: String = "TND",
)

