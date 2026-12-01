package tn.wakelni.client

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.screens.AddressesScreen
import tn.wakelni.client.ui.screens.CartScreen
import tn.wakelni.client.ui.screens.CheckoutScreen
import tn.wakelni.client.ui.screens.LoginScreen
import tn.wakelni.client.ui.screens.OrderDetailScreen
import tn.wakelni.client.ui.screens.OrdersScreen
import tn.wakelni.client.ui.screens.RegisterScreen
import tn.wakelni.client.ui.screens.RestaurantDetailScreen
import tn.wakelni.client.ui.screens.RestaurantsScreen
import tn.wakelni.client.ui.theme.WakelniTheme
import tn.wakelni.client.ui.viewmodel.AddressViewModel
import tn.wakelni.client.ui.viewmodel.AuthViewModel
import tn.wakelni.client.ui.viewmodel.CartViewModel
import tn.wakelni.client.ui.viewmodel.CheckoutViewModel
import tn.wakelni.client.ui.viewmodel.OrdersViewModel
import tn.wakelni.client.ui.viewmodel.RestaurantViewModel

import tn.wakelni.client.util.QaEnvironment

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QaEnvironment.applyIfEnabled(this)
        setContent {
            WakelniTheme {
                WakelniClientRoot()
            }
        }
    }
}

@Composable
private fun WakelniClientRoot(
    authViewModel: AuthViewModel = viewModel(),
    restaurantViewModel: RestaurantViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel(),
    addressViewModel: AddressViewModel = viewModel(),
    checkoutViewModel: CheckoutViewModel = viewModel(),
    ordersViewModel: OrdersViewModel = viewModel(),
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()

    val currentProfile = authState.profile
    LaunchedEffect(currentProfile?.id) {
        restaurantViewModel.bindUser(currentProfile?.id)
        addressViewModel.bindUser(currentProfile?.id)
        ordersViewModel.bindUser(currentProfile?.id)
    }

    if (authState.isInitializing) {
        LoadingView()
        return
    }

    if (currentProfile == null) {
        val authNavController = rememberNavController()
        NavHost(navController = authNavController, startDestination = "login") {
            composable("login") {
                LoginScreen(
                    isBusy = authState.isBusy,
                    errorMessage = authState.errorMessage,
                    resetSuccess = authState.resetSuccess,
                    onSignIn = { email, pwd -> authViewModel.signIn(email, pwd) },
                    onSendReset = { email -> authViewModel.sendPasswordReset(email) },
                    onClearMessages = { authViewModel.clearMessages() },
                    onNavigateToRegister = {
                        authViewModel.clearMessages()
                        authNavController.navigate("register")
                    },
                )
            }
            composable("register") {
                RegisterScreen(
                    isBusy = authState.isBusy,
                    errorMessage = authState.errorMessage,
                    onRegister = { name, email, phone, pwd, lang ->
                        authViewModel.register(name, email, phone, pwd, lang)
                    },
                    onClearMessages = { authViewModel.clearMessages() },
                    onNavigateToLogin = {
                        authViewModel.clearMessages()
                        authNavController.popBackStack()
                    },
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val restaurantsState by restaurantViewModel.restaurantsState.collectAsStateWithLifecycle()
    val menuState by restaurantViewModel.menuState.collectAsStateWithLifecycle()
    val cartState by cartViewModel.cartState.collectAsStateWithLifecycle()
    val addressState by addressViewModel.uiState.collectAsStateWithLifecycle()
    val checkoutState by checkoutViewModel.uiState.collectAsStateWithLifecycle()
    val ordersListState by ordersViewModel.listState.collectAsStateWithLifecycle()
    val orderDetailState by ordersViewModel.detailState.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = "restaurants") {
        composable("restaurants") {
            val recentIds = ordersListState.orders.map { it.restaurantId }.distinct().toSet()
            RestaurantsScreen(
                uiState = restaurantsState,
                cartItemCount = cartState.totalItemCount,
                selectedAddress = addressState.selectedAddress,
                favoriteIds = currentProfile.favoriteRestaurantIds.toSet(),
                recentRestaurantIds = recentIds,
                onToggleFavorite = { rId, currentlyFav ->
                    restaurantViewModel.toggleFavorite(currentProfile.id, rId, currentlyFav)
                },
                onRestaurantClick = { r -> navController.navigate("restaurant/${r.id}") },
                onOpenOrders = { navController.navigate("orders") },
                onOpenAddresses = { navController.navigate("addresses") },
                onOpenCart = { navController.navigate("cart") },
                onSignOut = {
                    restaurantViewModel.bindUser(null)
                    addressViewModel.bindUser(null)
                    ordersViewModel.bindUser(null)
                    cartViewModel.clear()
                    checkoutViewModel.reset()
                    authViewModel.signOut()
                },
            )
        }
        composable(
            route = "restaurant/{restaurantId}",
            arguments = listOf(navArgument("restaurantId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
            RestaurantDetailScreen(
                restaurantId = restaurantId,
                menuState = menuState,
                cartState = cartState,
                onLoadMenu = { id -> restaurantViewModel.loadRestaurantMenu(id) },
                onBack = { navController.popBackStack() },
                onAddItem = { rId, rName, item, opts, delta, notes ->
                    cartViewModel.addItem(rId, rName, item, opts, delta, notes)
                },
                onIncrement = { itemId -> cartViewModel.increment(itemId) },
                onDecrement = { itemId -> cartViewModel.decrement(itemId) },
                onConfirmSwitch = { cartViewModel.confirmRestaurantSwitch() },
                onDismissSwitch = { cartViewModel.dismissRestaurantSwitch() },
                onOpenCart = { navController.navigate("cart") },
            )
        }
        composable("cart") {
            CartScreen(
                cartState = cartState,
                onBack = { navController.popBackStack() },
                onIncrement = { itemId -> cartViewModel.increment(itemId) },
                onDecrement = { itemId -> cartViewModel.decrement(itemId) },
                onRemove = { itemId -> cartViewModel.remove(itemId) },
                onClear = { cartViewModel.clear() },
                onCheckout = {
                    checkoutViewModel.reset()
                    navController.navigate("checkout")
                },
            )
        }
        composable("addresses") {
            AddressesScreen(
                uiState = addressState,
                onBack = { navController.popBackStack() },
                onSelectAddress = { id -> addressViewModel.selectAddress(id) },
                onSaveAddress = { addr, onDone -> addressViewModel.saveAddress(addr, onDone) },
                onDeleteAddress = { id -> addressViewModel.deleteAddress(id) },
                onClearError = { addressViewModel.clearError() },
            )
        }
        composable("checkout") {
            val restLocation = restaurantsState.restaurants
                .find { it.id == cartState.restaurantId }?.location
            CheckoutScreen(
                cartState = cartState,
                selectedAddress = addressState.selectedAddress,
                restaurantLocation = restLocation,
                checkoutState = checkoutState,
                onLoadSettings = { checkoutViewModel.loadSettings() },
                onApplyPromoCode = { code, rId, sub -> checkoutViewModel.applyPromoCode(code, rId, sub) },
                onClearPromo = { checkoutViewModel.clearPromo() },
                onManageAddresses = { navController.navigate("addresses") },
                onPlaceOrder = {
                    checkoutViewModel.placeOrder(
                        client = currentProfile,
                        restaurantId = cartState.restaurantId,
                        cartItems = cartState.items,
                        deliveryAddress = addressState.selectedAddress,
                        onOrderSuccess = { cartViewModel.clear() },
                    )
                },
                onTrackOrder = { orderId ->
                    checkoutViewModel.reset()
                    navController.navigate("order/$orderId") {
                        popUpTo("restaurants")
                    }
                },
                onBack = { navController.popBackStack() },
                onBackToRestaurants = {
                    checkoutViewModel.reset()
                    navController.popBackStack("restaurants", inclusive = false)
                },
            )
        }
        composable("orders") {
            OrdersScreen(
                uiState = ordersListState,
                onOrderClick = { orderId -> navController.navigate("order/$orderId") },
                onBack = { navController.popBackStack() },
            )
        }
        composable("order/{orderId}") { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
            OrderDetailScreen(
                orderId = orderId,
                uiState = orderDetailState,
                onObserveOrder = { ordersViewModel.observeOrderDetail(it) },
                onCancelOrder = { ordersViewModel.cancelOrder(it) },
                onReorder = { order ->
                    val restName = restaurantsState.restaurants
                        .find { it.id == order.restaurantId }?.name ?: "Restaurant"
                    val cartItems = order.items.map { oi ->
                        tn.wakelni.client.ui.viewmodel.CartItem(
                            menuItem = tn.wakelni.client.data.model.MenuItem(
                                id = oi.menuItemId,
                                name = oi.nameSnapshot,
                                price = oi.priceSnapshot,
                                available = true,
                            ),
                            quantity = oi.quantity,
                            selectedOptions = oi.selectedOptions,
                            specialInstructions = oi.specialInstructions,
                        )
                    }
                    cartViewModel.reorder(order.restaurantId, restName, cartItems)
                    navController.navigate("cart")
                },
                onSubmitReview = { order, rating, comment ->
                    restaurantViewModel.submitReview(
                        orderId = order.id,
                        restaurantId = order.restaurantId,
                        clientId = currentProfile.id,
                        clientName = currentProfile.name,
                        rating = rating,
                        comment = comment,
                        onDone = {},
                    )
                },
                onSubmitSupport = { order, subject, message ->
                    restaurantViewModel.submitSupportCase(
                        orderId = order.id,
                        restaurantId = order.restaurantId,
                        reporterUid = currentProfile.id,
                        subject = subject,
                        message = message,
                        onDone = {},
                    )
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
