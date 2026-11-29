package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.Restaurant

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
}

