package tn.wakelni.courier.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.theme.WakelniSpacing
import tn.wakelni.courier.ui.viewmodel.DeliveryHistoryUiState
import tn.wakelni.courier.ui.viewmodel.DeliveryRequestItem
import tn.wakelni.courier.util.CourierHistoryHelper
import tn.wakelni.courier.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryHistoryScreen(
    uiState: DeliveryHistoryUiState,
    onLoadMore: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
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

            when {
                uiState.isLoading && uiState.items.isEmpty() -> LoadingView()
                uiState.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(WakelniSpacing.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_delivery_history),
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
                        item(key = "earnings_summary") {
                            val totalPayout = uiState.items.sumOf { it.order.deliveryFee }
                            val totalCod = uiState.items.sumOf { it.order.total }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(WakelniSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.xs),
                                ) {
                                    Text(
                                        text = "Earnings & COD Breakdown",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Completed deliveries")
                                        Text("${uiState.items.size}", fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Delivery fee earnings")
                                        Text(Validation.formatPriceTnd(totalPayout), fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("COD cash collected")
                                        Text(Validation.formatPriceTnd(totalCod), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        items(uiState.items, key = { it.order.id }) { item ->
                            HistoryOrderCard(item = item)
                        }

                        if (uiState.hasMore) {
                            item(key = "load_more_history") {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.btn_load_more))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryOrderCard(item: DeliveryRequestItem) {
    val order = item.order
    val restaurantName = item.restaurant?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.restaurant_fallback_name)
    val destination = listOf(order.deliveryAddress.street, order.deliveryAddress.city)
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifBlank { "-" }
    val completedAt = CourierHistoryHelper.formatCompletionTimestamp(
        order.updatedAt ?: order.createdAt,
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(WakelniSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WakelniSpacing.xs),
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
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = restaurantName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = destination,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.completed_at_label, completedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

