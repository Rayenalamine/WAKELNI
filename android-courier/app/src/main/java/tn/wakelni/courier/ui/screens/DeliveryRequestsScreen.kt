package tn.wakelni.courier.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.CourierAvailability
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.theme.WakelniSpacing
import tn.wakelni.courier.ui.viewmodel.DeliveryRequestItem
import tn.wakelni.courier.ui.viewmodel.DeliveryRequestsUiState
import tn.wakelni.courier.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryRequestsScreen(
    uiState: DeliveryRequestsUiState,
    availability: CourierAvailability,
    hasActiveDelivery: Boolean = false,
    deliveredCount: Int = 0,
    totalPayoutTnd: Double = 0.0,
    onGoOnline: () -> Unit,
    onToggleAvailability: (Boolean) -> Unit = {},
    onOpenActiveDelivery: () -> Unit = {},
    onAcceptOrder: (Order) -> Unit,
    onDismissOrder: (String) -> Unit,
) {
    var pendingConfirmOrder by remember { mutableStateOf<Order?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Wakelni Courier", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (availability == CourierAvailability.ONLINE) "Online • Ready for requests" else "Offline • Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (availability == CourierAvailability.ONLINE) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
                actions = {
                    Switch(
                        checked = availability == CourierAvailability.ONLINE,
                        onCheckedChange = onToggleAvailability,
                        modifier = Modifier.padding(end = WakelniSpacing.md),
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Courier Summary & Active Delivery Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(WakelniSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "$deliveredCount completed deliveries",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Payouts: ${Validation.formatPriceTnd(totalPayoutTnd)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (hasActiveDelivery) {
                        Button(onClick = onOpenActiveDelivery) {
                            Icon(Icons.Default.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Active Job")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (availability == CourierAvailability.ONLINE) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        ) {
                            Text(
                                text = if (availability == CourierAvailability.ONLINE) "ONLINE" else "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = uiState.errorMessage,
                    modifier = Modifier.padding(WakelniSpacing.lg),
                )
            }

            if (!uiState.feedbackMessage.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    ),
                ) {
                    Text(
                        text = uiState.feedbackMessage,
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(WakelniSpacing.md),
                    )
                }
            }

            when {
                availability == CourierAvailability.OFFLINE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(WakelniSpacing.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.requests_offline_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                            Text(
                                text = stringResource(R.string.requests_offline_desc),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(WakelniSpacing.lg))
                            Button(onClick = onGoOnline) {
                                Text(stringResource(R.string.btn_go_online))
                            }
                        }
                    }
                }

                uiState.isLoading && uiState.requests.isEmpty() -> {
                    LoadingView()
                }

                uiState.requests.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(WakelniSpacing.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_delivery_requests),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(WakelniSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                    ) {
                        items(uiState.requests, key = { it.order.id }) { item ->
                            DeliveryRequestCard(
                                item = item,
                                isClaiming = uiState.claimingOrderId == item.order.id,
                                isAnotherClaiming = uiState.claimingOrderId != null,
                                onAcceptClick = { pendingConfirmOrder = item.order },
                                onDismissClick = { onDismissOrder(item.order.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingConfirmOrder?.let { targetOrder ->
        AlertDialog(
            onDismissRequest = { pendingConfirmOrder = null },
            title = { Text(stringResource(R.string.accept_order_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.accept_order_confirm_msg,
                        targetOrder.id.take(8),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConfirmOrder = null
                        onAcceptOrder(targetOrder)
                    },
                ) {
                    Text(stringResource(R.string.btn_accept_delivery))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmOrder = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun DeliveryRequestCard(
    item: DeliveryRequestItem,
    isClaiming: Boolean,
    isAnotherClaiming: Boolean,
    onAcceptClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    val order = item.order
    val restaurantName = item.restaurant?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.restaurant_fallback_name)
    val restaurantAddress = item.restaurant?.address?.takeIf { it.isNotBlank() } ?: "-"
    val destination = order.deliveryAddress.city.takeIf { it.isNotBlank() }
        ?.let { "$it (exact address after accept)" }
        ?: "Djerba delivery area (exact address after accept)"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(WakelniSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.order_ref_label, order.id.take(8)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = Validation.formatPriceTnd(order.deliveryFee),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column {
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.destination_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = destination,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.delivery_meta_row,
                    Validation.formatDistanceKm(order.distanceKm),
                    order.paymentMethod,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(WakelniSpacing.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
            ) {
                OutlinedButton(
                    onClick = onDismissClick,
                    enabled = !isAnotherClaiming,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.btn_dismiss_request))
                }
                Button(
                    onClick = onAcceptClick,
                    enabled = !isAnotherClaiming,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isClaiming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.btn_accept_delivery))
                    }
                }
            }
        }
    }
}

