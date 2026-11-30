package tn.wakelni.courier.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.theme.WakelniSpacing
import tn.wakelni.courier.ui.viewmodel.ActiveDeliveryUiState
import tn.wakelni.courier.ui.viewmodel.DeliveryRequestItem
import tn.wakelni.courier.util.OrderEligibilityHelper
import tn.wakelni.courier.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveDeliveryScreen(
    uiState: ActiveDeliveryUiState,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.active_delivery_title)) },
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

            val current = uiState.selectedOrder ?: uiState.activeOrders.firstOrNull()
            when {
                uiState.isLoading && current == null -> LoadingView()
                current == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(WakelniSpacing.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_active_delivery),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> ActiveDeliveryBody(item = current)
            }
        }
    }
}

@Composable
private fun ActiveDeliveryBody(item: DeliveryRequestItem) {
    val order = item.order
    val status = OrderEligibilityHelper.parseStatus(order.status)
    val isTerminal = OrderEligibilityHelper.isTerminalOrderStatus(status)
    val restaurantName = item.restaurant?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.restaurant_fallback_name)
    val restaurantAddress = item.restaurant?.address?.takeIf { it.isNotBlank() } ?: "-"
    val destination = listOf(order.deliveryAddress.street, order.deliveryAddress.city)
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifBlank { "-" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(WakelniSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
    ) {
        if (isTerminal) {
            ErrorBanner(
                message = stringResource(
                    R.string.active_order_changed_notice,
                    localizedOrderStatus(status),
                ),
            )
        }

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
                        text = stringResource(R.string.order_ref_label, order.id.take(8)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = localizedOrderStatus(status),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = Validation.formatPriceTnd(order.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(WakelniSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Default.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.pickup_restaurant_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = restaurantName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = restaurantAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.destination_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (order.deliveryAddress.label.isNotBlank()) {
                            Text(
                                text = order.deliveryAddress.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = destination,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(WakelniSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.order_items_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                order.items.forEach { line ->
                    Text(
                        text = "${line.quantity}x ${line.nameSnapshot}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HorizontalDivider()
                Text(
                    text = stringResource(
                        R.string.delivery_meta_row,
                        Validation.formatDistanceKm(order.distanceKm),
                        order.paymentMethod,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Text(
                text = stringResource(R.string.courier_phase_d2_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(WakelniSpacing.lg),
            )
        }
    }
}

@Composable
private fun localizedOrderStatus(status: OrderStatus): String {
    return when (status) {
        OrderStatus.PLACED -> stringResource(R.string.order_status_placed)
        OrderStatus.ACCEPTED -> stringResource(R.string.order_status_accepted)
        OrderStatus.PREPARING -> stringResource(R.string.order_status_preparing)
        OrderStatus.READY -> stringResource(R.string.order_status_ready)
        OrderStatus.PICKED_UP -> stringResource(R.string.order_status_picked_up)
        OrderStatus.DELIVERED -> stringResource(R.string.order_status_delivered)
        OrderStatus.REJECTED -> stringResource(R.string.order_status_rejected)
        OrderStatus.CANCELLED -> stringResource(R.string.order_status_cancelled)
    }
}

