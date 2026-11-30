package tn.wakelni.client.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tn.wakelni.client.R

/**
 * Posts local notifications for real-time order status transitions (and FCM messages).
 * Respects Android 13+ POST_NOTIFICATIONS permission.
 */
object OrderStatusNotifier {
    private const val CHANNEL_ID = "wakelni_orders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_orders),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            mgr.createNotificationChannel(channel)
        }
    }

    fun notifyStatusChange(context: Context, orderId: String, newStatus: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.notif_order_updated, orderId.take(8), newStatus))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(orderId.hashCode(), notification)
    }
}

