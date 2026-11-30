package tn.wakelni.client.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tn.wakelni.client.R
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.maps.ServiceAreaValidator
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.InteractiveMapCard
import tn.wakelni.client.ui.components.MapMarker
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.CartState
import tn.wakelni.client.ui.viewmodel.CheckoutUiState
import tn.wakelni.client.util.OrderValidationError
import tn.wakelni.client.util.Pricing
import tn.wakelni.client.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartState: CartState,
    selectedAddress: Address?,
    restaurantLocation: GeoLocation?,
    checkoutState: CheckoutUiState,
    onLoadSettings: () -> Unit,
    onApplyPromoCode: (code: String, restaurantId: String, subtotal: Double) -> Unit = { _, _, _ -> },
    onClearPromo: () -> Unit = {},
    onManageAddresses: () -> Unit,
    onPlaceOrder: () -> Unit,
    onTrackOrder: (String) -> Unit,
    onBack: () -> Unit,
    onBackToRestaurants: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onLoadSettings()
    }
    var promoInput by remember { mutableStateOf(checkoutState.appliedPromoCode ?: "") }

    val placedOrderId = checkoutState.placedOrderId
    if (placedOrderId != null) {
        Scaffold { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(WakelniSpacing.xl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.lg))
                Text(
                    text = stringResource(R.string.order_placed_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                Text(
                    text = stringResource(
                        R.string.order_placed_message,
                        placedOrderId.take(8),
                        cartState.restaurantName ?: "",
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.xl))
                Button(onClick = { onTrackOrder(checkoutState.placedOrderId) }) {
                    Text(stringResource(R.string.btn_track_order))
                }
                Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                OutlinedButton(onClick = onBackToRestaurants) {
                    Text(stringResource(R.string.btn_back_to_restaurants))
                }
            }
        }
        return
    }

    val distanceKm = if (selectedAddress != null && restaurantLocation != null) {
        Pricing.haversineKm(restaurantLocation, selectedAddress.location)
    } else {
        0.0
    }
    val deliveryFee = Pricing.calculateDeliveryFee(
        checkoutState.settings.baseFee,
        checkoutState.settings.pricePerKm,
        distanceKm,
    )
    val serviceFee = Pricing.roundTnd(cartState.subtotal * checkoutState.settings.serviceFeeRate.coerceAtLeast(0.0))
    val discount = Pricing.roundTnd(checkoutState.discountAmount.coerceIn(0.0, cartState.subtotal))
    val total = Pricing.roundTnd((cartState.subtotal + deliveryFee + serviceFee - discount).coerceAtLeast(0.0))
    val isInServiceArea = selectedAddress == null || ServiceAreaValidator.isInsideDjerbaServiceArea(selectedAddress.location)

    val validationMessage = when (checkoutState.validationError) {
        OrderValidationError.EMPTY_CART -> stringResource(R.string.error_empty_cart)
        OrderValidationError.RESTAURANT_INACTIVE -> stringResource(R.string.error_restaurant_inactive)
        OrderValidationError.UNAVAILABLE_ITEMS -> stringResource(R.string.error_items_unavailable)
        OrderValidationError.MISSING_ADDRESS -> stringResource(R.string.error_select_address)
        OrderValidationError.OUTSIDE_SERVICE_AREA -> "Selected address is outside our Djerba delivery zone."
        OrderValidationError.BELOW_MIN_ORDER -> "Order subtotal is below this restaurant's minimum order."
        null -> checkoutState.errorMessage
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.checkout_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        if (cartState.items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                EmptyView(
                    message = stringResource(R.string.error_empty_cart),
                    actionLabel = stringResource(R.string.btn_back_to_restaurants),
                    onAction = onBackToRestaurants,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(WakelniSpacing.lg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(WakelniSpacing.lg),
        ) {
            if (validationMessage != null) {
                ErrorBanner(message = validationMessage)
            }

            // Delivery address card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(WakelniSpacing.lg)) {
                    Text(
                        stringResource(R.string.delivery_address_section),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                    if (selectedAddress != null) {
                        Text(selectedAddress.label, fontWeight = FontWeight.Bold)
                        Text(
                            "${selectedAddress.street}, ${selectedAddress.city}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            stringResource(R.string.choose_address),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                    OutlinedButton(onClick = onManageAddresses) {
                        Text(stringResource(R.string.addresses_title))
                    }
                }
            }

            if (selectedAddress != null && restaurantLocation != null) {
                InteractiveMapCard(
                    center = selectedAddress.location,
                    markers = listOf(
                        MapMarker("rest", cartState.restaurantName ?: "Restaurant", restaurantLocation, "#CF4318"),
                        MapMarker("dest", selectedAddress.label, selectedAddress.location, "#2F7D5B"),
                    ),
                    height = 160.dp,
                    statusBanner = if (!isInServiceArea) {
                        "Address is outside Djerba 25 km service area."
                    } else {
                        "Distance: $distanceKm km · Estimated fee based on configured zone rates"
                    },
                )
            }

            // Promo code card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(WakelniSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                ) {
                    Text("Promo Code", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it },
                            placeholder = { Text("Enter code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (checkoutState.appliedPromoCode != null) {
                            TextButton(onClick = {
                                promoInput = ""
                                onClearPromo()
                            }) {
                                Text("Clear")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    cartState.restaurantId?.let { rId ->
                                        onApplyPromoCode(promoInput, rId, cartState.subtotal)
                                    }
                                },
                                enabled = promoInput.isNotBlank(),
                            ) {
                                Text("Apply")
                            }
                        }
                    }
                    if (!checkoutState.promoMessage.isNullOrBlank()) {
                        Text(
                            text = checkoutState.promoMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (checkoutState.appliedPromoCode != null) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                }
            }

            // Order summary card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(WakelniSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                ) {
                    Text(
                        cartState.restaurantName ?: "",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    cartState.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.quantity}x ${item.menuItem.name}")
                                if (item.selectedOptions.isNotEmpty()) {
                                    Text(
                                        text = item.selectedOptions.joinToString(", "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (item.specialInstructions.isNotBlank()) {
                                    Text(
                                        text = "Note: ${item.specialInstructions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(Validation.formatPriceTnd(item.unitPrice * item.quantity))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = WakelniSpacing.xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.cart_subtotal))
                        Text(Validation.formatPriceTnd(cartState.subtotal))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${stringResource(R.string.delivery_fee_label)} (${distanceKm} km)")
                        Text(Validation.formatPriceTnd(deliveryFee))
                    }
                    if (serviceFee > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Service fee")
                            Text(Validation.formatPriceTnd(serviceFee))
                        }
                    }
                    if (discount > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Promo (${checkoutState.appliedPromoCode ?: ""})", color = MaterialTheme.colorScheme.secondary)
                            Text("-${Validation.formatPriceTnd(discount)}", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.total_label), fontWeight = FontWeight.Bold)
                        Text(
                            Validation.formatPriceTnd(total),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = WakelniSpacing.xs))

                    Text(
                        text = "${stringResource(R.string.payment_method_label)}: ${stringResource(R.string.payment_method_cash)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onPlaceOrder,
                enabled = !checkoutState.isSubmitting && selectedAddress != null && cartState.items.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    if (checkoutState.isSubmitting) stringResource(R.string.placing_order)
                    else stringResource(R.string.btn_place_order),
                )
            }
        }
    }
}

