package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.Promotion
import tn.wakelni.client.data.model.Restaurant
import tn.wakelni.client.data.model.Review
import tn.wakelni.client.data.model.SupportCase

/**
 * Real-time Firestore queries for active restaurants and their menuItems subcollections.
 */
class RestaurantRepository(private val context: Context) {

    private fun isConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    fun observeActiveRestaurants(): Flow<Result<List<Restaurant>>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("restaurants")
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toObject(Restaurant::class.java)?.copy(id = doc.id) }
                    ?.sortedBy { it.name.lowercase() }
                    ?: emptyList()
                trySend(Result.success(list))
            }

        awaitClose { registration.remove() }
    }

    suspend fun fetchFeaturedDishes(restaurants: List<Restaurant>): List<Pair<Restaurant, MenuItem>> {
        if (!isConfigured() || restaurants.isEmpty()) return emptyList()
        val result = mutableListOf<Pair<Restaurant, MenuItem>>()
        for (restaurant in restaurants.take(5)) {
            runCatching {
                val snap = db().collection("restaurants")
                    .document(restaurant.id)
                    .collection("menuItems")
                    .limit(12)
                    .get()
                    .await()
                snap.documents
                    .mapNotNull { d -> d.toObject(MenuItem::class.java)?.copy(id = d.id) }
                    .filter { it.available }
                    .forEach { item -> result.add(restaurant to item) }
            }
        }
        return result.take(30)
    }

    fun observeRestaurant(restaurantId: String): Flow<Result<Restaurant?>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.success(null))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("restaurants")
            .document(restaurantId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val item = snapshot?.takeIf { it.exists() }
                    ?.toObject(Restaurant::class.java)
                    ?.copy(id = snapshot.id)
                trySend(Result.success(item))
            }

        awaitClose { registration.remove() }
    }

    fun observeMenuItems(restaurantId: String): Flow<Result<List<MenuItem>>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("restaurants")
            .document(restaurantId)
            .collection("menuItems")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toObject(MenuItem::class.java)?.copy(id = doc.id) }
                    ?.sortedWith(compareBy({ it.category.lowercase() }, { it.name.lowercase() }))
                    ?: emptyList()
                trySend(Result.success(items))
            }

        awaitClose { registration.remove() }
    }

    suspend fun toggleFavoriteRestaurant(uid: String, restaurantId: String, isFavorite: Boolean): Result<Unit> {
        if (!isConfigured()) return Result.success(Unit)
        return try {
            val op = if (isFavorite) FieldValue.arrayUnion(restaurantId) else FieldValue.arrayRemove(restaurantId)
            db().collection("users").document(uid).update("favoriteRestaurantIds", op).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReviews(restaurantId: String): Flow<Result<List<Review>>> = callbackFlow {
        if (!isConfigured()) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }
        val registration = db()
            .collection("reviews")
            .whereEqualTo("restaurantId", restaurantId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toObject(Review::class.java)?.copy(id = doc.id) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(Result.success(items))
            }
        awaitClose { registration.remove() }
    }

    suspend fun submitReview(review: Review): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        return try {
            val payload = hashMapOf(
                "orderId" to review.orderId,
                "restaurantId" to review.restaurantId,
                "clientId" to review.clientId,
                "clientName" to review.clientName,
                "rating" to review.rating.coerceIn(1, 5),
                "comment" to review.comment.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val ref = db().collection("reviews").add(payload).await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitSupportCase(supportCase: SupportCase): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        return try {
            val payload = hashMapOf(
                "orderId" to supportCase.orderId,
                "restaurantId" to supportCase.restaurantId,
                "reporterUid" to supportCase.reporterUid,
                "reporterRole" to supportCase.reporterRole,
                "subject" to supportCase.subject.trim(),
                "message" to supportCase.message.trim(),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val ref = db().collection("supportCases").add(payload).await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validatePromoCode(code: String, restaurantId: String): Result<Promotion?> {
        if (!isConfigured() || code.isBlank()) return Result.success(null)
        return try {
            val snap = db()
                .collection("promotions")
                .whereEqualTo("code", code.trim().uppercase())
                .whereEqualTo("active", true)
                .get()
                .await()
            val promo = snap.documents
                .mapNotNull { d -> d.toObject(Promotion::class.java)?.copy(id = d.id) }
                .firstOrNull { it.restaurantId == null || it.restaurantId == restaurantId }
            Result.success(promo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

