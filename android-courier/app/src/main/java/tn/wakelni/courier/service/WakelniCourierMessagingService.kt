package tn.wakelni.courier.service

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.util.CourierNotificationHelper

/**
 * Firebase Cloud Messaging service for the Wakelni Courier app.
 *
 * Token lifecycle:
 * - Registers refreshed FCM tokens on users/{uid}.fcmToken ONLY when the caller is signed in
 *   and verified as an active (non-suspended) COURIER.
 * - Handles incoming FCM data payloads if a trusted backend/Cloud Function sends them.
 *   Note: Wakelni's Spark-plan backend does not currently deploy Cloud Functions to push FCM;
 *   in-app real-time notifications are emitted from Firestore listeners while active.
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
                if (CourierNotificationHelper.canRegisterFcmToken(profile, uid)) {
                    db.collection("users").document(uid).update("fcmToken", token)
                }
            }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return
        if (FirebaseAuth.getInstance().currentUser == null) return

        val orderId = message.data["orderId"] ?: return
        val type = message.data["type"] ?: ""
        val status = message.data["status"] ?: ""

        when (type) {
            "NEW_REQUEST" -> CourierNotifier.notifyNewRequest(applicationContext, orderId)
            "CANCELLED", "REASSIGNED" ->
                CourierNotifier.notifyOrderCancelledOrReassigned(applicationContext, orderId, type)
            else -> if (status.isNotBlank()) {
                CourierNotifier.notifyAssignedOrderUpdate(applicationContext, orderId, status)
            }
        }
    }
}
