package tn.wakelni.client.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tn.wakelni.client.R
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.OrderTracking
import tn.wakelni.client.maps.OsrmMapProvider
import tn.wakelni.client.maps.RouteResult
import tn.wakelni.client.maps.TrackingFreshnessHelper
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.InteractiveMapCard
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.components.MapMarker
import tn.wakelni.client.ui.components.StatusChip
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.OrderDetailUiState
import tn.wakelni.client.util.OrderTimelineHelper
import tn.wakelni.client.util.TimelineStep
import tn.wakelni.client.util.Validation
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    orderId: String,
    uiState: OrderDetailUiState,
    onObserveOrder: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onReorder: (Order) -> Unit = {},
    onSubmitReview: (order: Order, rating: Int, comment: String) -> Unit = { _, _, _ -> },
    onSubmitSupport: (order: Order, subject: String, message: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
) {
    LaunchedEffect(orderId) {
        onObserveOrder(orderId)
    }

    var showCancelDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.order_detail_title, orderId.take(8))) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = uiState.errorMessage,
                    modifier = Modifier.padding(WakelniSpacing.lg),
                )
            }

            if (!feedbackBanner.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Text(
                        text = feedbackBanner!!,
                        modifier = Modifier.padding(WakelniSpacing.md),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            val order = uiState.order
            when {
                uiState.isLoading && order == null -> LoadingView()
                order == null -> EmptyView(message = stringResource(R.string.no_orders))
                else -> {
                    OrderDetailBody(
                        order = order,
                        tracking = uiState.tracking,
                        isCancelling = uiState.isCancelling,
                        onRequestCancel = { showCancelDialog = true },
                        onReorder = { onReorder(order) },
                        onOpenReview = { showReviewDialog = true },
                        onOpenSupport = { showSupportDialog = true },
                    )
                }
            }
        }
    }

    val currentOrder = uiState.order
    if (showReviewDialog && currentOrder != null) {
        var rating by remember { mutableStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate this order") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            TextButton(onClick = { rating = star }) {
                                Text(if (star <= rating) "★" else "☆", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Your review (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    showReviewDialog = false
                    onSubmitReview(currentOrder, rating, comment)
                    feedbackBanner = "Thank you for your verified review!"
                }) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    if (showSupportDialog && currentOrder != null) {
        var subject by remember { mutableStateOf("Order #${currentOrder.id.take(8)} issue") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Report an Issue") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Describe the issue") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    enabled = message.isNotBlank(),
                    onClick = {
                        showSupportDialog = false
                        onSubmitSupport(currentOrder, subject, message)
                        feedbackBanner = "Support ticket submitted. Our team will review it shortly."
                    },
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(stringResource(R.string.btn_cancel_order)) },
            text = { Text(stringResource(R.string.cancel_order_confirm, orderId.take(8))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancelOrder(orderId)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel_order),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun OrderDetailBody(
    order: Order,
    tracking: OrderTracking?,
    isCancelling: Boolean,
    onRequestCancel: () -> Unit,
    onReorder: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSupport: () -> Unit,
) {
    val parsedStatus = OrderTimelineHelper.parseStatus(order.status)
    val timeline = remember(parsedStatus) { OrderTimelineHelper.buildTimeline(parsedStatus) }
    val isTerminal = OrderTimelineHelper.isTerminalCancelledOrRejected(parsedStatus)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(WakelniSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
    ) {
        // Status header card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(WakelniSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = localizedStatusLabel(parsedStatus),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = order.paymentMethod,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusChip(status = parsedStatus)
            }
        }

        // Visual progress timeline
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(WakelniSpacing.lg)) {
                Text(
                    text = stringResource(R.string.timeline_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.md))
                timeline.forEachIndexed { index, step ->
                    TimelineStepRow(
                        step = step,
                        isLast = index == timeline.lastIndex,
                    )
                }
            }
        }

        // Courier info card
        if (!isTerminal) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(WakelniSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.courier_section),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val courierText = if (!order.courierId.isNullOrBlank()) {
                            stringResource(R.string.courier_assigned, order.courierId.take(8))
                        } else {
                            stringResource(R.string.courier_pending)
                        }
                        Text(
                            text = courierText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Live tracking map card
        if (!isTerminal) {
            LiveTrackingCard(order = order, tracking = tracking)
        }

        // Items and totals
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(WakelniSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
            ) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.nameSnapshot}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = Validation.formatPriceTnd(item.priceSnapshot * item.quantity),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = WakelniSpacing.xs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.cart_subtotal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Validation.formatPriceTnd(order.subtotal),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.delivery_fee_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Validation.formatPriceTnd(order.deliveryFee),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.total_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = Validation.formatPriceTnd(order.total),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Client cancel action when PLACED
        if (OrderTimelineHelper.canClientCancel(parsedStatus)) {
            OutlinedButton(
                onClick = onRequestCancel,
                enabled = !isCancelling,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(stringResource(R.string.btn_cancel_order))
            }
        }

        if (!order.rejectionReason.isNullOrBlank() && parsedStatus == OrderStatus.REJECTED) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Text(
                    text = "Rejection reason: ${order.rejectionReason}",
                    modifier = Modifier.padding(WakelniSpacing.md),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
        ) {
            if (isTerminal || parsedStatus == OrderStatus.DELIVERED) {
                androidx.compose.material3.Button(
                    onClick = onReorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reorder")
                }
            }
            if (parsedStatus == OrderStatus.DELIVERED) {
                OutlinedButton(
                    onClick = onOpenReview,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Rate Order")
                }
            }
        }

        OutlinedButton(
            onClick = onOpenSupport,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Report Issue / Contact Support")
        }
    }
}

@Composable
private fun TimelineStepRow(
    step: TimelineStep,
    isLast: Boolean,
) {
    val isNegative = OrderTimelineHelper.isTerminalCancelledOrRejected(step.status)
    val dotColor = when {
        isNegative -> MaterialTheme.colorScheme.error
        step.isCompleted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(dotColor),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isNegative -> Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    step.isCompleted -> Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(24.dp)
                        .background(
                            if (step.isCompleted && !isNegative) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.width(WakelniSpacing.md))

        Text(
            text = localizedStatusLabel(step.status),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (step.isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isNegative -> MaterialTheme.colorScheme.error
                step.isCompleted -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun LiveTrackingCard(
    order: Order,
    tracking: OrderTracking?,
) {
    val context = LocalContext.current
    val hasValidLocation = OrderTimelineHelper.isValidTrackingLocation(tracking)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(WakelniSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.tracking_map_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            if (hasValidLocation && tracking != null) {
                val nowMs = System.currentTimeMillis()
                val updatedMs = tracking.updatedAt?.toDate()?.time
                val isStale = TrackingFreshnessHelper.isStale(updatedMs, nowMs)
                val ageSec = TrackingFreshnessHelper.ageSeconds(updatedMs, nowMs)
                val freshnessLabel = when {
                    ageSec == null -> "Location timestamp unavailable"
                    isStale -> "Location stale · last updated ${ageSec}s ago"
                    else -> "Live GPS · updated ${ageSec}s ago"
                }

                val destLoc = order.deliveryAddress.location
                val courierLoc = GeoLocation(lat = tracking.lat, lng = tracking.lng)
                var routeResult by remember { mutableStateOf<RouteResult?>(null) }
                LaunchedEffect(tracking.lat, tracking.lng, destLoc.lat, destLoc.lng) {
                    if (destLoc.lat != 0.0 || destLoc.lng != 0.0) {
                        routeResult = OsrmMapProvider().computeRoute(courierLoc, destLoc)
                    }
                }
                val routeSummary = routeResult?.let { " · Road ${it.distanceKm} km (~${it.etaMinutes} min)" } ?: ""
                val markers = buildList {
                    add(
                        MapMarker(
                            id = "courier",
                            label = "Courier",
                            location = courierLoc,
                            colorHex = if (isStale) "#D97706" else "#2563EB",
                        ),
                    )
                    if (destLoc.lat != 0.0 || destLoc.lng != 0.0) {
                        add(
                            MapMarker(
                                id = "destination",
                                label = order.deliveryAddress.label.ifBlank { "Destination" },
                                location = destLoc,
                                colorHex = "#2F7D5B",
                            ),
                        )
                    }
                }

                InteractiveMapCard(
                    center = courierLoc,
                    markers = markers,
                    polyline = routeResult?.polyline ?: emptyList(),
                    height = 220.dp,
                    statusBanner = "$freshnessLabel${routeSummary.ifBlank { " · Route unavailable" }}",
                    externalNavTarget = destLoc.takeIf { it.lat != 0.0 || it.lng != 0.0 },
                    externalNavLabel = order.deliveryAddress.label.ifBlank { "Delivery Address" },
                )

                Text(
                    text = String.format(
                        Locale.US,
                        "%.5f, %.5f",
                        tracking.lat,
                        tracking.lng,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val destAddress = order.deliveryAddress?.street?.takeIf { it.isNotBlank() } ?: ""
                OutlinedButton(
                    onClick = {
                        val label = Uri.encode(destAddress.ifBlank { "Courier" })
                        val geoUri = Uri.parse("geo:${tracking.lat},${tracking.lng}?q=${tracking.lat},${tracking.lng}($label)")
                        val intent = Intent(Intent.ACTION_VIEW, geoUri)
                        if (intent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.padding(end = WakelniSpacing.sm),
                    )
                    Text(stringResource(R.string.btn_open_in_maps))
                }
            } else {
                Text(
                    text = stringResource(R.string.tracking_waiting),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun localizedStatusLabel(status: OrderStatus): String {
    return when (status) {
        OrderStatus.PLACED -> stringResource(R.string.status_placed)
        OrderStatus.ACCEPTED -> stringResource(R.string.status_accepted)
        OrderStatus.PREPARING -> stringResource(R.string.status_preparing)
        OrderStatus.READY -> stringResource(R.string.status_ready)
        OrderStatus.PICKED_UP -> stringResource(R.string.status_picked_up)
        OrderStatus.DELIVERED -> stringResource(R.string.status_delivered)
        OrderStatus.REJECTED -> stringResource(R.string.status_rejected)
        OrderStatus.CANCELLED -> stringResource(R.string.status_cancelled)
    }
}

