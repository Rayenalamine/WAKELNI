package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.util.Validation

/**
 * Manages users/{uid}/addresses in Firestore, strictly scoped to the authenticated user's UID.
 */
class AddressRepository(private val context: Context) {

    private fun isConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()
    private fun currentUid(): String? = if (isConfigured()) FirebaseAuth.getInstance().currentUser?.uid else null

    fun observeAddresses(uid: String): Flow<Result<List<Address>>> = callbackFlow {
        if (!isConfigured() || currentUid() != uid) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }

        val registration = db()
            .collection("users")
            .document(uid)
            .collection("addresses")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toObject(Address::class.java)?.copy(id = doc.id) }
                    ?.sortedBy { it.label.lowercase() }
                    ?: emptyList()
                trySend(Result.success(list))
            }

        awaitClose { registration.remove() }
    }

    suspend fun saveAddress(uid: String, address: Address): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        if (currentUid() != uid) return Result.failure(SecurityException("Unauthorized address access"))
        if (!Validation.isValidAddressFields(address.label, address.street, address.city)) {
            return Result.failure(IllegalArgumentException("Invalid address fields"))
        }
        if (!Validation.isValidLatitude(address.location.lat) || !Validation.isValidLongitude(address.location.lng)) {
            return Result.failure(IllegalArgumentException("Invalid coordinates"))
        }

        val payload = hashMapOf(
            "label" to address.label.trim(),
            "street" to address.street.trim(),
            "city" to address.city.trim(),
            "location" to hashMapOf(
                "lat" to address.location.lat,
                "lng" to address.location.lng,
            ),
        )

        return try {
            val col = db().collection("users").document(uid).collection("addresses")
            if (address.id.isBlank()) {
                val ref = col.add(payload).await()
                Result.success(ref.id)
            } else {
                col.document(address.id).set(payload).await()
                Result.success(address.id)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(uid: String, addressId: String): Result<Unit> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase not configured"))
        if (currentUid() != uid) return Result.failure(SecurityException("Unauthorized address access"))

        return try {
            db().collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

