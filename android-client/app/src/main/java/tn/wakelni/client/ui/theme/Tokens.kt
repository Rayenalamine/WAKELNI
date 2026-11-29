package tn.wakelni.client.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tn.wakelni.client.data.model.OrderStatus

/**
 * Color, spacing, and shape tokens mirrored from design/tokens.json.
 */
object WakelniLightColors {
    val Background = Color(0xFFFFF8F1)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF6ECE2)
    val Primary = Color(0xFFCF4318)
    val OnPrimary = Color(0xFFFFFFFF)
    val Secondary = Color(0xFF2F7D5B)
    val OnSecondary = Color(0xFFFFFFFF)
    val Accent = Color(0xFFF4B942)
    val OnAccent = Color(0xFF1F1A17)
    val TextPrimary = Color(0xFF1F1A17)
    val TextSecondary = Color(0xFF6B5F57)
    val Divider = Color(0xFFEADFD4)
    val Error = Color(0xFFC62828)
    val Success = Color(0xFF2E7D32)
}

object WakelniDarkColors {
    val Background = Color(0xFF14110F)
    val Surface = Color(0xFF1E1A17)
    val SurfaceVariant = Color(0xFF2A2420)
    val Primary = Color(0xFFFF8A5C)
    val OnPrimary = Color(0xFF1A0F0A)
    val Secondary = Color(0xFF5FC79A)
    val OnSecondary = Color(0xFF0F1A15)
    val Accent = Color(0xFFF4B942)
    val OnAccent = Color(0xFF1F1A17)
    val TextPrimary = Color(0xFFF5EDE6)
    val TextSecondary = Color(0xFFB8A99C)
    val Divider = Color(0xFF3A322C)
    val Error = Color(0xFFFF6B6B)
    val Success = Color(0xFF5FC79A)
}

object WakelniSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

data class StatusBadgeColors(val bg: Color, val text: Color)

fun orderStatusColors(status: OrderStatus, darkTheme: Boolean): StatusBadgeColors {
    return if (!darkTheme) {
        when (status) {
            OrderStatus.PLACED -> StatusBadgeColors(Color(0xFFFEF3C7), Color(0xFF92400E))
            OrderStatus.ACCEPTED -> StatusBadgeColors(Color(0xFFDBEAFE), Color(0xFF1E40AF))
            OrderStatus.PREPARING -> StatusBadgeColors(Color(0xFFFFEDD5), Color(0xFF9A3412))
            OrderStatus.READY -> StatusBadgeColors(Color(0xFFCCFBF1), Color(0xFF115E59))
            OrderStatus.PICKED_UP -> StatusBadgeColors(Color(0xFFEDE9FE), Color(0xFF5B21B6))
            OrderStatus.DELIVERED -> StatusBadgeColors(Color(0xFFDCFCE7), Color(0xFF166534))
            OrderStatus.REJECTED -> StatusBadgeColors(Color(0xFFFEE2E2), Color(0xFF991B1B))
            OrderStatus.CANCELLED -> StatusBadgeColors(Color(0xFFF3F4F6), Color(0xFF374151))
        }
    } else {
        when (status) {
            OrderStatus.PLACED -> StatusBadgeColors(Color(0xFF451A03), Color(0xFFFDE68A))
            OrderStatus.ACCEPTED -> StatusBadgeColors(Color(0xFF172554), Color(0xFFBFDBFE))
            OrderStatus.PREPARING -> StatusBadgeColors(Color(0xFF431407), Color(0xFFFED7AA))
            OrderStatus.READY -> StatusBadgeColors(Color(0xFF042F2E), Color(0xFF99F6E4))
            OrderStatus.PICKED_UP -> StatusBadgeColors(Color(0xFF2E1065), Color(0xFFDDD6FE))
            OrderStatus.DELIVERED -> StatusBadgeColors(Color(0xFF052E16), Color(0xFFBBF7D0))
            OrderStatus.REJECTED -> StatusBadgeColors(Color(0xFF450A0A), Color(0xFFFECACA))
            OrderStatus.CANCELLED -> StatusBadgeColors(Color(0xFF27272A), Color(0xFFE4E4E7))
        }
    }
}

