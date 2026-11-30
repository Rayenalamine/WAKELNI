package tn.wakelni.courier.util

import com.google.firebase.Timestamp
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Pure Kotlin helpers for courier completed delivery history filtering,
 * client-side pagination, and timestamp formatting.
 */
object CourierHistoryHelper {

    const val PAGE_SIZE = 20

    fun filterCompletedHistory(orders: List<Order>, courierUid: String): List<Order> {
        if (courierUid.isBlank()) return emptyList()
        return orders
            .filter {
                it.courierId == courierUid &&
                    OrderEligibilityHelper.parseStatus(it.status) == OrderStatus.DELIVERED
            }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
    }

    fun paginateHistory(allCompleted: List<Order>, visibleLimit: Int): List<Order> {
        if (visibleLimit <= 0) return emptyList()
        return allCompleted.take(visibleLimit)
    }

    fun hasMoreHistory(allCompleted: List<Order>, visibleLimit: Int): Boolean {
        return allCompleted.size > visibleLimit.coerceAtLeast(0)
    }

    fun formatCompletionTimestamp(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "-"
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return formatter.format(date)
    }
}

