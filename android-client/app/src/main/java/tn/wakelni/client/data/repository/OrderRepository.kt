package tn.wakelni.client.data.repository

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
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.OrderTracking
import tn.wakelni.client.util.OrderTimelineHelper

/**
 * Real-time Firestore operations for the authenticated customer's own orders and live tracking.
 */
class OrderRepository(private val context: Context) {

    private fun isConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()
    private fun currentUid(): String? = if (isConfigured()) FirebaseAuth.getInstance().currentUser?.uid else null

    fun observeClientOrders(clientUid: String): Flow<Result<List<Order>>> = callbackFlow {
        if (!isConfigured() || currentUid() != clientUid) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }

        // Single-field whereEqualTo avoids composite index requirements; sorted client-side.
        val registration = db()
            .collection("orders")
            .whereEqualTo("clientId", clientUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val raw = snapshot?.documents
                    ?.mapNotNull { d -> d.toObject(Order::class.java)?.copy(id = d.id) }
                    ?: emptyList()
                trySend(Result.success(OrderTimelineHelper.filterOwnedOrders(raw, clientUid)))
            }

        awaitClose { registration.remove() }
    }

    fun observeOrder(orderId: String, clientUid: String): Flow<Result<Order?>> = callbackFlow {
        if (!isConfigured() || currentUid() != clientUid) {
            trySend(Result.success(null))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("orders")
            .document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val order = snapshot?.takeIf { it.exists() }
                    ?.toObject(Order::class.java)
                    ?.copy(id = snapshot.id)
                if (order != null && order.clientId != clientUid) {
                    trySend(Result.failure(SecurityException("Unauthorized order access")))
                    return@addSnapshotListener
                }
                trySend(Result.success(order))
            }

        awaitClose { registration.remove() }
    }

    fun observeOrderTracking(orderId: String): Flow<Result<OrderTracking?>> = callbackFlow {
        if (!isConfigured() || currentUid() == null) {
            trySend(Result.success(null))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("orderTracking")
            .document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Missing tracking document or pre-assignment state is handled gracefully.
                    trySend(Result.success(null))
                    return@addSnapshotListener
                }
                val tracking = snapshot?.takeIf { it.exists() }
                    ?.toObject(OrderTracking::class.java)
                trySend(Result.success(tracking))
            }

        awaitClose { registration.remove() }
    }

    /**
     * Cancels a PLACED order owned by clientUid, matching firestore.rules:
     * affectedKeys().hasOnly(['status', 'updatedAt', 'statusHistory']) and append-only statusHistory.
     */
    suspend fun cancelOrder(orderId: String, clientUid: String): Result<Unit> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        if (currentUid() != clientUid) return Result.failure(SecurityException("Unauthorized"))

        return try {
            val updates = hashMapOf<String, Any>(
                "status" to OrderStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp(),
                "statusHistory" to FieldValue.arrayUnion(
                    hashMapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "at" to Timestamp.now(),
                        "by" to clientUid,
                    ),
                ),
            )
            db().collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

