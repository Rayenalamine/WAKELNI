package tn.wakelni.courier.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.data.model.Restaurant
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.util.ClaimRejectionReason
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthValidator
import tn.wakelni.courier.util.CourierTrackingHelper
import tn.wakelni.courier.util.OrderEligibilityHelper
import tn.wakelni.courier.util.TransitionRejectionReason
import java.util.concurrent.ConcurrentHashMap

class ClaimConflictException(val reason: ClaimRejectionReason) : Exception(reason.name)
class TransitionConflictException(val reason: TransitionRejectionReason) : Exception(reason.name)

sealed class ClaimOrderResult {
    data class Success(val orderId: String) : ClaimOrderResult()
    data class Rejected(
        val reason: ClaimRejectionReason,
        val rawMessage: String? = null,
    ) : ClaimOrderResult()
}

sealed class TransitionOrderResult {
    data class Success(val orderId: String, val newStatus: OrderStatus) : TransitionOrderResult()
    data class Rejected(
        val reason: TransitionRejectionReason,
        val rawMessage: String? = null,
    ) : TransitionOrderResult()
}

/**
 * Real-time delivery request discovery, restaurant lookup, and atomic courier claiming.
 *
 * Security:
 * - Always derives the courier UID from FirebaseAuth.currentUser?.uid.
 * - Re-verifies active non-suspended COURIER profile before claiming.
 * - Uses a Firestore transaction updating only ['courierId', 'updatedAt'] to match firestore.rules.
 */
class CourierDeliveryRepository(private val context: Context) {

    private val restaurantCache = ConcurrentHashMap<String, Restaurant>()

    private fun isConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    fun observeAvailableRequests(): Flow<Result<List<Order>>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.failure(IllegalStateException("Firebase not configured")))
            close()
            return@callbackFlow
        }

        val registration = db().collection("orders")
            .whereEqualTo("status", OrderStatus.READY.name)
            .whereEqualTo("courierId", null)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Order::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.success(orders))
            }

        awaitClose { registration.remove() }
    }

    fun observeAssignedOrders(courierUid: String): Flow<Result<List<Order>>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.failure(IllegalStateException("Firebase not configured")))
            close()
            return@callbackFlow
        }

        val registration = db().collection("orders")
            .whereEqualTo("courierId", courierUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Order::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.success(orders))
            }

        awaitClose { registration.remove() }
    }

    fun observeOrder(orderId: String): Flow<Result<Order?>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.failure(IllegalStateException("Firebase not configured")))
            close()
            return@callbackFlow
        }

        val registration = db().collection("orders").document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val order = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(Order::class.java)?.copy(id = snapshot.id)
                } else {
                    null
                }
                trySend(Result.success(order))
            }

        awaitClose { registration.remove() }
    }

    suspend fun getRestaurant(restaurantId: String): Restaurant? {
        if (restaurantId.isBlank() || !isConfigured()) return null
        restaurantCache[restaurantId]?.let { return it }
        return runCatching {
            val snap = db().collection("restaurants").document(restaurantId).get().await()
            if (snap.exists()) {
                snap.toObject(Restaurant::class.java)?.copy(id = snap.id)?.also {
                    restaurantCache[restaurantId] = it
                }
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Atomically claims a READY unassigned order for the currently authenticated courier.
     * Matches firestore.rules:
     *   isNonSuspendedCourier()
     *   && affectedKeys().hasOnly(['courierId', 'updatedAt'])
     *   && resource.data.status == 'READY'
     *   && resource.data.courierId == null
     *   && request.resource.data.courierId == request.auth.uid
     */
    suspend fun claimOrderAtomically(orderId: String): ClaimOrderResult {
        if (!isConfigured()) {
            return ClaimOrderResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER)
        }
        val uid = auth().currentUser?.uid
            ?: return ClaimOrderResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER)

        return try {
            val userSnap = db().collection("users").document(uid).get().await()
            val profile = if (userSnap.exists()) {
                userSnap.toObject(UserProfile::class.java)?.copy(id = userSnap.id)
            } else {
                null
            }
            if (CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized) {
                return ClaimOrderResult.Rejected(ClaimRejectionReason.NOT_AUTHORIZED_COURIER)
            }

            val orderRef = db().collection("orders").document(orderId)
            db().runTransaction { tx ->
                val snap = tx.get(orderRef)
                if (!snap.exists()) {
                    throw ClaimConflictException(ClaimRejectionReason.ORDER_MISSING)
                }
                val currentStatus = snap.getString("status")
                val currentCourierId = snap.getString("courierId")
                if (!currentCourierId.isNullOrBlank()) {
                    throw ClaimConflictException(ClaimRejectionReason.ALREADY_ASSIGNED)
                }
                if (currentStatus != OrderStatus.READY.name) {
                    throw ClaimConflictException(ClaimRejectionReason.ORDER_NOT_READY)
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "courierId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()

            ClaimOrderResult.Success(orderId)
        } catch (conflict: ClaimConflictException) {
            ClaimOrderResult.Rejected(conflict.reason)
        } catch (e: Exception) {
            ClaimOrderResult.Rejected(ClaimRejectionReason.ORDER_NOT_READY, e.localizedMessage)
        }
    }

    /**
     * Atomically transitions an assigned order (READY -> PICKED_UP or PICKED_UP -> DELIVERED)
     * matching firestore.rules:
     *   isNonSuspendedCourier()
     *   && resource.data.courierId == request.auth.uid
     *   && affectedKeys().hasOnly(['status', 'updatedAt', 'statusHistory'])
     *   && isValidStatusHistoryAppend(request.resource.data.status)
     */
    suspend fun transitionOrderStatus(
        orderId: String,
        targetStatus: OrderStatus,
    ): TransitionOrderResult {
        if (!isConfigured()) {
            return TransitionOrderResult.Rejected(TransitionRejectionReason.NOT_AUTHORIZED_COURIER)
        }
        val uid = auth().currentUser?.uid
            ?: return TransitionOrderResult.Rejected(TransitionRejectionReason.NOT_AUTHORIZED_COURIER)

        return try {
            val userSnap = db().collection("users").document(uid).get().await()
            val profile = if (userSnap.exists()) {
                userSnap.toObject(UserProfile::class.java)?.copy(id = userSnap.id)
            } else {
                null
            }
            if (CourierAuthValidator.validateCourierProfile(profile) !is CourierAuthCheckResult.Authorized) {
                return TransitionOrderResult.Rejected(TransitionRejectionReason.NOT_AUTHORIZED_COURIER)
            }

            val orderRef = db().collection("orders").document(orderId)
            db().runTransaction { tx ->
                val snap = tx.get(orderRef)
                if (!snap.exists()) {
                    throw TransitionConflictException(TransitionRejectionReason.ORDER_MISSING)
                }
                val currentCourierId = snap.getString("courierId")
                if (currentCourierId != uid) {
                    throw TransitionConflictException(TransitionRejectionReason.NOT_ASSIGNED_TO_COURIER)
                }
                val currentStatus = OrderEligibilityHelper.parseStatus(snap.getString("status").orEmpty())
                if (currentStatus == targetStatus) {
                    throw TransitionConflictException(TransitionRejectionReason.DUPLICATE_TRANSITION)
                }
                if (CourierTrackingHelper.allowedNextStatus(currentStatus) != targetStatus) {
                    throw TransitionConflictException(TransitionRejectionReason.INVALID_TRANSITION)
                }

                val historyEntry = hashMapOf(
                    "status" to targetStatus.name,
                    "at" to Timestamp.now(),
                    "by" to uid,
                )
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to targetStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "statusHistory" to FieldValue.arrayUnion(historyEntry),
                    ),
                )
            }.await()

            TransitionOrderResult.Success(orderId, targetStatus)
        } catch (conflict: TransitionConflictException) {
            TransitionOrderResult.Rejected(conflict.reason)
        } catch (e: Exception) {
            TransitionOrderResult.Rejected(
                TransitionRejectionReason.INVALID_TRANSITION,
                e.localizedMessage,
            )
        }
    }

    /**
     * Writes live courier coordinates to orderTracking/{orderId} matching firestore.rules
     * and android-client's OrderTracking model.
     */
    suspend fun updateOrderTracking(orderId: String, lat: Double, lng: Double): Result<Unit> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Firebase not configured"))
        }
        val uid = auth().currentUser?.uid
            ?: return Result.failure(SecurityException("Not signed in"))

        val basePayload = CourierTrackingHelper.buildTrackingPayload(uid, lat, lng)
            ?: return Result.failure(IllegalArgumentException("Invalid tracking payload"))

        return try {
            val payload = HashMap<String, Any>(basePayload).apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db().collection("orderTracking").document(orderId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitSupportCase(subject: String, message: String, orderId: String? = null): Result<String> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Firebase not configured"))
        }
        val uid = auth().currentUser?.uid
            ?: return Result.failure(SecurityException("Not signed in"))
        return try {
            val payload = hashMapOf(
                "orderId" to orderId,
                "reporterUid" to uid,
                "reporterRole" to "COURIER",
                "subject" to subject.trim(),
                "message" to message.trim(),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val ref = db().collection("supportCases").add(payload).await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

