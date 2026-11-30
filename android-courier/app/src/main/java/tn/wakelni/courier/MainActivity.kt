package tn.wakelni.courier

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.ListAlt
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
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.wakelni.courier.service.CourierLocationService
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.screens.ActiveDeliveryScreen
import tn.wakelni.courier.ui.screens.CourierProfileScreen
import tn.wakelni.courier.ui.screens.DeliveryRequestsScreen
import tn.wakelni.courier.ui.screens.LoginScreen
import tn.wakelni.courier.ui.theme.WakelniTheme
import tn.wakelni.courier.ui.viewmodel.CourierViewModel
import tn.wakelni.courier.ui.viewmodel.DeliveryViewModel

private enum class CourierTab {
    REQUESTS,
    ACTIVE,
    PROFILE,
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WakelniTheme {
                WakelniCourierRoot()
            }
        }
    }
}

@Composable
private fun WakelniCourierRoot(
    courierViewModel: CourierViewModel = viewModel(),
    deliveryViewModel: DeliveryViewModel = viewModel(),
) {
    val uiState by courierViewModel.uiState.collectAsStateWithLifecycle()
    val requestsState by deliveryViewModel.requestsState.collectAsStateWithLifecycle()
    val activeState by deliveryViewModel.activeState.collectAsStateWithLifecycle()
    val trackingState by CourierLocationService.state.collectAsStateWithLifecycle()

    val profile = uiState.profile
    LaunchedEffect(profile?.id, profile?.suspended) {
        deliveryViewModel.bindCourier(profile)
    }

    var selectedTab by rememberSaveable { mutableStateOf(CourierTab.REQUESTS) }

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
                            selected = selectedTab == CourierTab.REQUESTS,
                            onClick = {
                                deliveryViewModel.clearFeedback()
                                selectedTab = CourierTab.REQUESTS
                            },
                            icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_requests)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == CourierTab.ACTIVE,
                            onClick = { selectedTab = CourierTab.ACTIVE },
                            icon = { Icon(Icons.Default.DeliveryDining, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_active)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == CourierTab.PROFILE,
                            onClick = { selectedTab = CourierTab.PROFILE },
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_profile)) },
                        )
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (selectedTab) {
                        CourierTab.REQUESTS -> DeliveryRequestsScreen(
                            uiState = requestsState,
                            availability = uiState.availability,
                            onGoOnline = { courierViewModel.toggleAvailability(true) },
                            onAcceptOrder = { order ->
                                deliveryViewModel.acceptOrder(order) {
                                    selectedTab = CourierTab.ACTIVE
                                }
                            },
                            onDismissOrder = { orderId -> deliveryViewModel.dismissRequest(orderId) },
                        )
                        CourierTab.ACTIVE -> ActiveDeliveryScreen(
                            uiState = activeState,
                            trackingState = trackingState,
                            onConfirmPickup = { order -> deliveryViewModel.confirmPickup(order) },
                            onCompleteDelivery = { order -> deliveryViewModel.completeDelivery(order) },
                            onStartLocationSharing = { order ->
                                deliveryViewModel.startLocationSharing(order)
                            },
                            onStopLocationSharing = { deliveryViewModel.stopLocationSharing() },
                        )
                        CourierTab.PROFILE -> CourierProfileScreen(
                            profile = profile,
                            availability = uiState.availability,
                            isUpdatingAvailability = uiState.isUpdatingAvailability,
                            errorMessage = uiState.errorMessage,
                            onToggleAvailability = { available ->
                                courierViewModel.toggleAvailability(available)
                            },
                            onSignOut = {
                                deliveryViewModel.stopLocationSharing()
                                selectedTab = CourierTab.REQUESTS
                                courierViewModel.signOut()
                            },
                        )
                    }
                }
            }
        }
    }
}
