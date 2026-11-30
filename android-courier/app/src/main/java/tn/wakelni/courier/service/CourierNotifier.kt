package tn.wakelni.courier.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tn.wakelni.courier.MainActivity
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.util.CourierDeepLinkTab
import tn.wakelni.courier.util.CourierNotificationEvent
import tn.wakelni.courier.util.NotificationDeduplicator

/**
 * Manages courier notification channels, runtime permission checks, deduplication,
 * and deep-link PendingIntents for new delivery requests and assigned order updates.
 */
object CourierNotifier {
    const val CHANNEL_REQUESTS = "wakelni_courier_requests"
    const val CHANNEL_UPDATES = "wakelni_courier_updates"
    const val EXTRA_NOTIFICATION_TAB = "extra_notification_tab"
    const val EXTRA_NOTIFICATION_ORDER_ID = "extra_notification_order_id"

    private val deduplicator = NotificationDeduplicator()

    fun clearDeduplication() {
        deduplicator.clear()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reqChannel = NotificationChannel(
                CHANNEL_REQUESTS,
                context.getString(R.string.notif_channel_requests),
                NotificationManager.IMPORTANCE_HIGH,
            )
            val updChannel = NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.notif_channel_updates),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            mgr.createNotificationChannel(reqChannel)
            mgr.createNotificationChannel(updChannel)
        }
    }

    fun notifyNewRequest(context: Context, orderId: String) {
        if (!hasNotificationPermission(context)) return
        if (!deduplicator.shouldEmit(CourierNotificationEvent.NEW_REQUEST, orderId, OrderStatus.READY.name)) {
            return
        }
        ensureChannels(context)
        postNotification(
            context = context,
            channelId = CHANNEL_REQUESTS,
            notificationId = ("req:$orderId").hashCode(),
            title = context.getString(R.string.notif_new_request_title),
            body = context.getString(R.string.notif_new_request_body, orderId.take(8)),
            tab = CourierDeepLinkTab.REQUESTS,
            orderId = orderId,
        )
    }

    fun notifyAssignedOrderUpdate(context: Context, orderId: String, status: String) {
        if (!hasNotificationPermission(context)) return
        if (!deduplicator.shouldEmit(CourierNotificationEvent.ASSIGNED_UPDATED, orderId, status)) {
            return
        }
        ensureChannels(context)
        val tab = if (status == OrderStatus.DELIVERED.name) {
            CourierDeepLinkTab.HISTORY
        } else {
            CourierDeepLinkTab.ACTIVE
        }
        postNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = ("upd:$orderId").hashCode(),
            title = context.getString(R.string.notif_assigned_update_title),
            body = context.getString(R.string.notif_assigned_update_body, orderId.take(8), status),
            tab = tab,
            orderId = orderId,
        )
    }

    fun notifyOrderCancelledOrReassigned(context: Context, orderId: String, stateTag: String) {
        if (!hasNotificationPermission(context)) return
        if (!deduplicator.shouldEmit(CourierNotificationEvent.ORDER_CANCELLED_OR_REASSIGNED, orderId, stateTag)) {
            return
        }
        ensureChannels(context)
        postNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = ("cancel:$orderId").hashCode(),
            title = context.getString(R.string.notif_order_cancelled_title),
            body = context.getString(R.string.notif_order_cancelled_body, orderId.take(8)),
            tab = CourierDeepLinkTab.REQUESTS,
            orderId = orderId,
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        tab: CourierDeepLinkTab,
        orderId: String,
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_TAB, tab.name)
            putExtra(EXTRA_NOTIFICATION_ORDER_ID, orderId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}

