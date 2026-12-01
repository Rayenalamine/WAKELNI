package tn.wakelni.courier.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.GeoLocation
import tn.wakelni.courier.data.model.Order
import tn.wakelni.courier.data.model.OrderStatus
import tn.wakelni.courier.maps.OsrmCourierProvider
import tn.wakelni.courier.maps.RouteResult
import tn.wakelni.courier.maps.TrackingFreshnessHelper
import tn.wakelni.courier.service.CourierLocationService
import tn.wakelni.courier.service.TrackingServiceState
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.InteractiveMapCard
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.components.MapMarker
import tn.wakelni.courier.ui.theme.WakelniSpacing
import tn.wakelni.courier.ui.viewmodel.ActiveDeliveryUiState
import tn.wakelni.courier.ui.viewmodel.DeliveryRequestItem
import tn.wakelni.courier.util.OrderEligibilityHelper
import tn.wakelni.courier.util.Validation
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveDeliveryScreen(
    uiState: ActiveDeliveryUiState,
    trackingState: TrackingServiceState,
    onConfirmPickup: (Order) -> Unit,
    onCompleteDelivery: (Order) -> Unit,
    onStartLocationSharing: (Order) -> Unit,
    onStopLocationSharing: () -> Unit,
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

            if (!uiState.statusFeedback.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    ),
                ) {
                    Text(
                        text = uiState.statusFeedback,
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(WakelniSpacing.md),
                    )
                }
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
                else -> ActiveDeliveryBody(
                    item = current,
                    isTransitioning = uiState.isTransitioning,
                    trackingState = trackingState,
                    onConfirmPickup = onConfirmPickup,
                    onCompleteDelivery = onCompleteDelivery,
                    onStartLocationSharing = onStartLocationSharing,
                    onStopLocationSharing = onStopLocationSharing,
                )
            }
        }
    }
}

@Composable
private fun ActiveDeliveryBody(
    item: DeliveryRequestItem,
    isTransitioning: Boolean,
    trackingState: TrackingServiceState,
    onConfirmPickup: (Order) -> Unit,
    onCompleteDelivery: (Order) -> Unit,
    onStartLocationSharing: (Order) -> Unit,
    onStopLocationSharing: () -> Unit,
) {
    val context = LocalContext.current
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

    var hasLocationPermission by remember {
        mutableStateOf(CourierLocationService.hasLocationPermission(context))
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var showPickupDialog by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        permissionDenied = !granted
        if (granted) {
            onStartLocationSharing(order)
        }
    }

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

        // Order header card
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

        // Live GPS Tracking card (only for active READY / PICKED_UP orders)
        if (!isTerminal) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(WakelniSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = if (trackingState.isSharing) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = stringResource(R.string.gps_tracking_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Text(
                        text = stringResource(R.string.location_rationale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (trackingState.gpsDisabled) {
                        ErrorBanner(message = stringResource(R.string.gps_disabled_error))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.btn_open_location_settings))
                        }
                    } else if (permissionDenied && !hasLocationPermission) {
                        ErrorBanner(message = stringResource(R.string.location_permission_denied))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.btn_open_app_settings))
                        }
                    }

                    if (!trackingState.errorMessage.isNullOrBlank()) {
                        ErrorBanner(message = trackingState.errorMessage)
                    }

                    if (trackingState.isSharing && trackingState.activeOrderId == order.id) {
                        val nowMs = System.currentTimeMillis()
                        val isStale = TrackingFreshnessHelper.isStale(trackingState.lastUpdateMs, nowMs)
                        val ageSec = TrackingFreshnessHelper.ageSeconds(trackingState.lastUpdateMs, nowMs)
                        val freshnessText = when {
                            ageSec == null -> "Acquiring GPS fix..."
                            isStale -> "GPS stale · last fix ${ageSec}s ago"
                            else -> "Live GPS · updated ${ageSec}s ago"
                        }
                        val coords = if (trackingState.lastLat != null && trackingState.lastLng != null) {
                            String.format(
                                Locale.US,
                                "%.5f, %.5f",
                                trackingState.lastLat,
                                trackingState.lastLng,
                            )
                        } else {
                            stringResource(R.string.gps_acquiring)
                        }
                        Text(
                            text = stringResource(R.string.gps_sharing_active, coords),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium,
                        )
                        val markers = buildList {
                            item.restaurant?.location?.let { rLoc ->
                                if (rLoc.lat != 0.0 || rLoc.lng != 0.0) {
                                    add(MapMarker("rest", restaurantName, rLoc, "#CF4318"))
                                }
                            }
                            if (order.deliveryAddress.location.lat != 0.0 || order.deliveryAddress.location.lng != 0.0) {
                                add(MapMarker("dest", destination, order.deliveryAddress.location, "#2F7D5B"))
                            }
                            if (trackingState.lastLat != null && trackingState.lastLng != null) {
                                add(
                                    MapMarker(
                                        "courier",
                                        "You",
                                        GeoLocation(trackingState.lastLat, trackingState.lastLng),
                                        if (isStale) "#D97706" else "#2563EB",
                                    ),
                                )
                            }
                        }
                        val originForRoute = if (trackingState.lastLat != null && trackingState.lastLng != null) {
                            GeoLocation(trackingState.lastLat, trackingState.lastLng)
                        } else {
                            item.restaurant?.location
                        }
                        val destForRoute = if (status == OrderStatus.READY) {
                            item.restaurant?.location ?: order.deliveryAddress.location
                        } else {
                            order.deliveryAddress.location
                        }
                        var routeResult by remember { mutableStateOf<RouteResult?>(null) }
                        LaunchedEffect(originForRoute, destForRoute) {
                            if (originForRoute != null && (destForRoute.lat != 0.0 || destForRoute.lng != 0.0)) {
                                routeResult = OsrmCourierProvider().computeRoute(originForRoute, destForRoute)
                            }
                        }
                        val routeSuffix = routeResult?.let { " · Road ${it.distanceKm} km (~${it.etaMinutes} min)" }
                            ?: " · Road route unavailable (use Navigate in Maps)"
                        val phaseLabel = if (status == OrderStatus.READY) "To Restaurant" else "To Customer"
                        if (markers.isNotEmpty()) {
                            InteractiveMapCard(
                                center = markers.last().location,
                                markers = markers,
                                polyline = routeResult?.polyline ?: emptyList(),
                                height = 220.dp,
                                statusBanner = "$phaseLabel · $freshnessText$routeSuffix",
                                externalNavTarget = destForRoute.takeIf { it.lat != 0.0 || it.lng != 0.0 },
                                externalNavLabel = if (status == OrderStatus.READY) restaurantName else destination,
                            )
                        }
                        OutlinedButton(
                            onClick = onStopLocationSharing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.btn_stop_gps))
                        }
                    } else {
                        Button(
                            onClick = {
                                if (CourierLocationService.hasLocationPermission(context)) {
                                    hasLocationPermission = true
                                    onStartLocationSharing(order)
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.btn_start_gps))
                        }
                    }
                }
            }
        }

        // Restaurant pickup & delivery destination card + navigation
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
                    Column(modifier = Modifier.weight(1f)) {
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
                    Column(modifier = Modifier.weight(1f)) {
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

                val navTarget = if (status == OrderStatus.READY && item.restaurant != null) {
                    item.restaurant.location to restaurantName
                } else {
                    order.deliveryAddress.location to destination
                }
                if (navTarget.first.lat != 0.0 || navTarget.first.lng != 0.0) {
                    OutlinedButton(
                        onClick = {
                            val label = Uri.encode(navTarget.second)
                            val uri = Uri.parse(
                                "geo:${navTarget.first.lat},${navTarget.first.lng}?q=${navTarget.first.lat},${navTarget.first.lng}($label)",
                            )
                            val intent = Intent(Intent.ACTION_VIEW, uri)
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
                        Text(
                            if (status == OrderStatus.READY) {
                                stringResource(R.string.btn_navigate_restaurant)
                            } else {
                                stringResource(R.string.btn_navigate_customer)
                            },
                        )
                    }
                }
            }
        }

        // Items summary card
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

        // Lifecycle action button: READY -> PICKED_UP or PICKED_UP -> DELIVERED
        if (status == OrderStatus.READY) {
            Button(
                onClick = { showPickupDialog = true },
                enabled = !isTransitioning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (isTransitioning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.btn_confirm_pickup))
                }
            }
        } else if (status == OrderStatus.PICKED_UP) {
            Button(
                onClick = { showCompleteDialog = true },
                enabled = !isTransitioning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (isTransitioning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.btn_complete_delivery))
                }
            }
        }
    }

    if (showPickupDialog) {
        AlertDialog(
            onDismissRequest = { showPickupDialog = false },
            title = { Text(stringResource(R.string.btn_confirm_pickup)) },
            text = { Text(stringResource(R.string.confirm_pickup_msg, order.id.take(8))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPickupDialog = false
                        onConfirmPickup(order)
                    },
                ) {
                    Text(stringResource(R.string.btn_confirm_pickup))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickupDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }

    if (showCompleteDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text(stringResource(R.string.btn_complete_delivery)) },
            text = { Text(stringResource(R.string.complete_delivery_msg, order.id.take(8))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCompleteDialog = false
                        onCompleteDelivery(order)
                    },
                ) {
                    Text(stringResource(R.string.btn_complete_delivery))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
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
