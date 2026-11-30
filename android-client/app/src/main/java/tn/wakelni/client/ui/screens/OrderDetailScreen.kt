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
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.OrderTracking
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.LoadingView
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
    onBack: () -> Unit,
) {
    LaunchedEffect(orderId) {
        onObserveOrder(orderId)
    }

    var showCancelDialog by remember { mutableStateOf(false) }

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
                    )
                }
            }
        }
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
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val gridColor = MaterialTheme.colorScheme.outlineVariant

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 4
                        val rows = 3
                        for (i in 1 until cols) {
                            val x = size.width * i / cols
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        }
                        for (j in 1 until rows) {
                            val y = size.height * j / rows
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }

                        val courierPt = Offset(size.width * 0.38f, size.height * 0.55f)
                        val destPt = Offset(size.width * 0.78f, size.height * 0.35f)

                        drawLine(
                            color = primaryColor,
                            start = courierPt,
                            end = destPt,
                            strokeWidth = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                        )
                        drawCircle(color = primaryColor, radius = 14f, center = courierPt)
                        drawCircle(color = secondaryColor, radius = 12f, center = destPt)
                    }
                }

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

