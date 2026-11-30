package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.DeliverySettings
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.Restaurant
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.maps.ServiceAreaValidator
import tn.wakelni.client.ui.viewmodel.CartItem
import tn.wakelni.client.util.OrderDraftResult
import tn.wakelni.client.util.OrderPayloadBuilder
import tn.wakelni.client.util.OrderValidationError

class OrderValidationException(val error: OrderValidationError) : IllegalStateException(error.name)

interface OrderSubmitter {
    suspend fun fetchDeliverySettings(): Result<DeliverySettings>
    suspend fun submitOrder(
        client: UserProfile,
        restaurantId: String,
        cartItems: List<CartItem>,
        deliveryAddress: Address,
        discountAmount: Double = 0.0,
        promoCode: String? = null,
    ): Result<String>
}

/**
 * Handles reading settings/delivery, re-validating restaurant and menu items from Firestore,
 * and writing PLACED orders matching firestore.rules.
 */
class CheckoutRepository(private val context: Context) : OrderSubmitter {

    private fun isConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    override suspend fun fetchDeliverySettings(): Result<DeliverySettings> {
        if (!isConfigured()) return Result.success(DeliverySettings())
        return try {
            val snap = db().collection("settings").document("delivery").get().await()
            val settings = if (snap.exists()) {
                snap.toObject(DeliverySettings::class.java) ?: DeliverySettings()
            } else {
                DeliverySettings()
            }
            Result.success(settings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun submitOrder(
        client: UserProfile,
        restaurantId: String,
        cartItems: List<CartItem>,
        deliveryAddress: Address,
        discountAmount: Double,
        promoCode: String?,
    ): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseAuth.getInstance().currentUser?.uid
        if (authUid == null || authUid != client.id) {
            return Result.failure(SecurityException("Authenticated client UID mismatch"))
        }

        return try {
            val restSnap = db().collection("restaurants").document(restaurantId).get().await()
            val restaurant = restSnap.takeIf { it.exists() }
                ?.toObject(Restaurant::class.java)
                ?.copy(id = restSnap.id)

            val menuSnap = db()
                .collection("restaurants")
                .document(restaurantId)
                .collection("menuItems")
                .get()
                .await()

            val menuById = menuSnap.documents
                .mapNotNull { d -> d.toObject(MenuItem::class.java)?.copy(id = d.id) }
                .associateBy { it.id }

            val settings = fetchDeliverySettings().getOrElse { DeliverySettings() }

            val draftResult = OrderPayloadBuilder.buildDraft(
                client = client,
                restaurantId = restaurantId,
                restaurantActive = restaurant?.active == true && !restaurant.isTemporarilyClosed,
                restaurantLocation = restaurant?.location ?: deliveryAddress.location,
                cartItems = cartItems,
                latestMenuById = menuById,
                deliveryAddress = deliveryAddress,
                settings = settings,
                serviceAreaValid = ServiceAreaValidator.isInsideDjerbaServiceArea(deliveryAddress.location),
                minOrderAmount = restaurant?.minOrderAmount ?: 0.0,
                discountAmount = discountAmount,
                promoCode = promoCode,
            )

            val draft = when (draftResult) {
                is OrderDraftResult.Invalid -> return Result.failure(OrderValidationException(draftResult.reason))
                is OrderDraftResult.Valid -> draftResult.draft
            }

            val payload = hashMapOf(
                "clientId" to draft.clientId,
                "clientName" to draft.clientName,
                "clientPhone" to draft.clientPhone,
                "restaurantId" to draft.restaurantId,
                "courierId" to null,
                "items" to draft.items.map { item ->
                    hashMapOf(
                        "menuItemId" to item.menuItemId,
                        "nameSnapshot" to item.nameSnapshot,
                        "priceSnapshot" to item.priceSnapshot,
                        "quantity" to item.quantity,
                        "selectedOptions" to item.selectedOptions,
                        "specialInstructions" to item.specialInstructions,
                    )
                },
                "subtotal" to draft.subtotal,
                "deliveryFee" to draft.deliveryFee,
                "serviceFee" to draft.serviceFee,
                "discountAmount" to draft.discountAmount,
                "promoCode" to draft.promoCode,
                "distanceKm" to draft.distanceKm,
                "total" to draft.total,
                "deliveryAddress" to hashMapOf(
                    "label" to draft.deliveryAddress.label,
                    "street" to draft.deliveryAddress.street,
                    "city" to draft.deliveryAddress.city,
                    "location" to hashMapOf(
                        "lat" to draft.deliveryAddress.location.lat,
                        "lng" to draft.deliveryAddress.location.lng,
                    ),
                ),
                "paymentMethod" to draft.paymentMethod,
                "status" to draft.status,
                "statusHistory" to listOf(
                    hashMapOf(
                        "status" to draft.status,
                        "at" to Timestamp.now(),
                        "by" to draft.clientId,
                    ),
                ),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val docRef = db().collection("orders").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

