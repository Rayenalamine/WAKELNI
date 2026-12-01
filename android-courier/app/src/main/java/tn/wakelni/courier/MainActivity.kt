package tn.wakelni.courier

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import tn.wakelni.courier.service.CourierLocationService
import tn.wakelni.courier.service.CourierNotifier
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.screens.ActiveDeliveryScreen
import tn.wakelni.courier.ui.screens.CourierProfileScreen
import tn.wakelni.courier.ui.screens.DeliveryHistoryScreen
import tn.wakelni.courier.ui.screens.DeliveryRequestsScreen
import tn.wakelni.courier.ui.screens.LoginScreen
import tn.wakelni.courier.ui.theme.WakelniTheme
import tn.wakelni.courier.ui.viewmodel.CourierViewModel
import tn.wakelni.courier.ui.viewmodel.DeliveryViewModel
import tn.wakelni.courier.util.CourierDeepLinkTab
import tn.wakelni.courier.util.CourierNotificationHelper
import tn.wakelni.courier.util.NotificationRoute
import tn.wakelni.courier.util.QaEnvironment

class MainActivity : AppCompatActivity() {

    private val pendingRoute = MutableStateFlow<NotificationRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QaEnvironment.applyIfEnabled(this)
        enableEdgeToEdge()
        handleNotificationIntent(intent)
        setContent {
            WakelniTheme {
                WakelniCourierRoot(
                    pendingRouteFlow = pendingRoute,
                    onRouteConsumed = { pendingRoute.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val tabExtra = intent?.getStringExtra(CourierNotifier.EXTRA_NOTIFICATION_TAB)
        val orderIdExtra = intent?.getStringExtra(CourierNotifier.EXTRA_NOTIFICATION_ORDER_ID)
        if (!tabExtra.isNullOrBlank() || !orderIdExtra.isNullOrBlank()) {
            pendingRoute.value = CourierNotificationHelper.resolveDeepLink(tabExtra, orderIdExtra)
        }
    }
}

@Composable
private fun WakelniCourierRoot(
    pendingRouteFlow: MutableStateFlow<NotificationRoute?>,
    onRouteConsumed: () -> Unit,
    courierViewModel: CourierViewModel = viewModel(),
    deliveryViewModel: DeliveryViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by courierViewModel.uiState.collectAsStateWithLifecycle()
    val requestsState by deliveryViewModel.requestsState.collectAsStateWithLifecycle()
    val activeState by deliveryViewModel.activeState.collectAsStateWithLifecycle()
    val historyState by deliveryViewModel.historyState.collectAsStateWithLifecycle()
    val trackingState by CourierLocationService.state.collectAsStateWithLifecycle()
    val pendingRoute by pendingRouteFlow.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Permission result handled gracefully by CourierNotifier */ }

    val profile = uiState.profile
    LaunchedEffect(profile?.id, profile?.suspended) {
        deliveryViewModel.bindCourier(profile)
        if (profile != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CourierNotifier.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(CourierDeepLinkTab.REQUESTS) }

    LaunchedEffect(pendingRoute, profile?.id) {
        val route = pendingRoute ?: return@LaunchedEffect
        if (profile != null) {
            selectedTab = route.tab
            if (route.tab == CourierDeepLinkTab.ACTIVE && !route.orderId.isNullOrBlank()) {
                deliveryViewModel.observeOrderDetail(route.orderId)
            }
            onRouteConsumed()
        }
    }

    when {
        uiState.isInitializing -> LoadingView()
        profile == null -> LoginScreen(
            uiState = uiState,
            onSignIn = { email, password -> courierViewModel.signIn(email, password) },
            onResetPassword = { email -> courierViewModel.sendPasswordReset(email) },
            onClearError = { courierViewModel.clearError() },
        )
        else -> {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == CourierDeepLinkTab.REQUESTS,
                            onClick = {
                                deliveryViewModel.clearFeedback()
                                selectedTab = CourierDeepLinkTab.REQUESTS
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_requests)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == CourierDeepLinkTab.ACTIVE,
                            onClick = { selectedTab = CourierDeepLinkTab.ACTIVE },
                            icon = { Icon(Icons.Default.DeliveryDining, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_active)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == CourierDeepLinkTab.HISTORY,
                            onClick = { selectedTab = CourierDeepLinkTab.HISTORY },
                            icon = { Icon(Icons.Default.History, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_history)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == CourierDeepLinkTab.PROFILE,
                            onClick = { selectedTab = CourierDeepLinkTab.PROFILE },
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_profile)) },
                        )
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (selectedTab) {
                        CourierDeepLinkTab.REQUESTS -> DeliveryRequestsScreen(
                            uiState = requestsState,
                            availability = uiState.availability,
                            hasActiveDelivery = activeState.activeOrders.isNotEmpty(),
                            deliveredCount = historyState.items.size,
                            totalPayoutTnd = historyState.items.sumOf { it.order.deliveryFee },
                            onGoOnline = { courierViewModel.toggleAvailability(true) },
                            onToggleAvailability = { online -> courierViewModel.toggleAvailability(online) },
                            onOpenActiveDelivery = { selectedTab = CourierDeepLinkTab.ACTIVE },
                            onAcceptOrder = { order ->
                                deliveryViewModel.acceptOrder(order) {
                                    selectedTab = CourierDeepLinkTab.ACTIVE
                                }
                            },
                            onDismissOrder = { orderId -> deliveryViewModel.dismissRequest(orderId) },
                        )
                        CourierDeepLinkTab.ACTIVE -> ActiveDeliveryScreen(
                            uiState = activeState,
                            trackingState = trackingState,
                            onConfirmPickup = { order -> deliveryViewModel.confirmPickup(order) },
                            onCompleteDelivery = { order -> deliveryViewModel.completeDelivery(order) },
                            onStartLocationSharing = { order ->
                                deliveryViewModel.startLocationSharing(order)
                            },
                            onStopLocationSharing = { deliveryViewModel.stopLocationSharing() },
                        )
                        CourierDeepLinkTab.HISTORY -> DeliveryHistoryScreen(
                            uiState = historyState,
                            onLoadMore = { deliveryViewModel.loadMoreHistory() },
                        )
                        CourierDeepLinkTab.PROFILE -> CourierProfileScreen(
                            profile = profile,
                            availability = uiState.availability,
                            isUpdatingAvailability = uiState.isUpdatingAvailability,
                            errorMessage = uiState.errorMessage,
                            onToggleAvailability = { available ->
                                courierViewModel.toggleAvailability(available)
                            },
                            onSubmitSupport = { subject, message ->
                                deliveryViewModel.submitSupportCase(subject, message)
                            },
                            onSignOut = {
                                deliveryViewModel.stopLocationSharing()
                                selectedTab = CourierDeepLinkTab.REQUESTS
                                courierViewModel.signOut()
                            },
                        )
                    }
                }
            }
        }
    }
}
