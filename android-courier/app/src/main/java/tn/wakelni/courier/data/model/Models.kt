package tn.wakelni.courier.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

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
 * Courier availability state derived from users/{uid}.isAvailable.
 */
enum class CourierAvailability {
    ONLINE,
    OFFLINE,
}

/**
 * Document stored in users/{uid}.
 * Exact schema compatibility with web/src/types/models.ts.
 */
data class UserProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "",
    val restaurantId: String? = null,
    val suspended: Boolean = false,
    val isAvailable: Boolean? = null,
    val language: String = "en",
    val createdAt: Timestamp? = null,
)

