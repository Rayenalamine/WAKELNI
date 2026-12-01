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
    val favoriteRestaurantIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
)

data class Restaurant(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val address: String = "",
    val cuisineType: String = "",
    val location: GeoLocation = GeoLocation(),
    val phone: String = "",
    val openingHours: String = "",
    val imageUrl: String? = null,
    val logoUrl: String? = null,
    val coverUrl: String? = null,
    val active: Boolean = true,
    @field:PropertyName("isTemporarilyClosed")
    @get:PropertyName("isTemporarilyClosed")
    val isTemporarilyClosed: Boolean = false,
    val prepTimeMinutes: Int = 25,
    val minOrderAmount: Double = 0.0,
    val averageRating: Double? = null,
    val reviewCount: Int = 0,
    val qaSimulationOnly: Boolean = false,
    val catalogStatus: String = "",
    val deliveryFee: Double = 2.5,
    val createdAt: Timestamp? = null,
)

data class MenuItemOption(
    val id: String = "",
    val name: String = "",
    val priceDelta: Double = 0.0,
)

data class MenuItemOptionGroup(
    val id: String = "",
    val name: String = "",
    val required: Boolean = false,
    val maxSelect: Int = 1,
    val options: List<MenuItemOption> = emptyList(),
)

data class MenuItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val imageUrl: String? = null,
    val available: Boolean = true,
    val ingredients: List<String> = emptyList(),
    val ingredientsVerified: Boolean = false,
    val priceConflict: Boolean = false,
    val priceNote: String = "",
    val optionGroups: List<MenuItemOptionGroup> = emptyList(),
)

data class OrderItem(
    val menuItemId: String = "",
    val nameSnapshot: String = "",
    val priceSnapshot: Double = 0.0,
    val quantity: Int = 1,
    val selectedOptions: List<String> = emptyList(),
    val specialInstructions: String = "",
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
    val serviceFee: Double = 0.0,
    val discountAmount: Double = 0.0,
    val promoCode: String? = null,
    val distanceKm: Double = 0.0,
    val total: Double = 0.0,
    val deliveryAddress: Address = Address(),
    val paymentMethod: String = "CASH",
    val status: String = OrderStatus.PLACED.name,
    val rejectionReason: String? = null,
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
    val serviceFeeRate: Double = 0.0,
    val currency: String = "TND",
)

data class Promotion(
    @DocumentId val id: String = "",
    val code: String = "",
    val restaurantId: String? = null,
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val maxDiscount: Double? = null,
    val active: Boolean = true,
)

data class Review(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val restaurantId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Timestamp? = null,
)

data class SupportCase(
    @DocumentId val id: String = "",
    val orderId: String? = null,
    val restaurantId: String? = null,
    val reporterUid: String = "",
    val reporterRole: String = UserRole.CLIENT.name,
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val createdAt: Timestamp? = null,
)

