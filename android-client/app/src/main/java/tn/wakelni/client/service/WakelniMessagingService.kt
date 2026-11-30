package tn.wakelni.client.service

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase Cloud Messaging service compatible with Wakelni's Spark-plan setup.
 * Syncs refreshed FCM tokens to users/{uid}.fcmToken when signed in and displays push alerts.
 */
class WakelniMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .update("fcmToken", token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val orderId = message.data["orderId"] ?: "order"
        val status = message.data["status"] ?: message.notification?.body ?: return
        OrderStatusNotifier.notifyStatusChange(applicationContext, orderId, status)
    }
}

