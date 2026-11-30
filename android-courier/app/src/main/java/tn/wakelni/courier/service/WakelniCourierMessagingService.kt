package tn.wakelni.courier.service

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthValidator

/**
 * Firebase Cloud Messaging service for the Wakelni Courier app.
 * Registers refreshed FCM tokens on users/{uid}.fcmToken ONLY when the caller
 * is authenticated and verified as an active (non-suspended) COURIER.
 */
class WakelniCourierMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid).get()
            .addOnSuccessListener { snap ->
                val profile = if (snap.exists()) {
                    snap.toObject(UserProfile::class.java)?.copy(id = snap.id)
                } else {
                    null
                }
                if (CourierAuthValidator.validateCourierProfile(profile) is CourierAuthCheckResult.Authorized) {
                    db.collection("users").document(uid).update("fcmToken", token)
                }
            }
    }
}

