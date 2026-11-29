package tn.wakelni.client

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.screens.CartScreen
import tn.wakelni.client.ui.screens.LoginScreen
import tn.wakelni.client.ui.screens.RegisterScreen
import tn.wakelni.client.ui.screens.RestaurantDetailScreen
import tn.wakelni.client.ui.screens.RestaurantsScreen
import tn.wakelni.client.ui.theme.WakelniTheme
import tn.wakelni.client.ui.viewmodel.AuthViewModel
import tn.wakelni.client.ui.viewmodel.CartViewModel
import tn.wakelni.client.ui.viewmodel.RestaurantViewModel

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    if (authState.isInitializing) {
        LoadingView()
        return
    }

    if (authState.profile == null) {
        NavHost(navController = navController, startDestination = "login") {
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
                        navController.navigate("register")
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
                        navController.popBackStack()
                    },
                )
            }
        }
        return
    }

    val restaurantsState by restaurantViewModel.restaurantsState.collectAsStateWithLifecycle()
    val menuState by restaurantViewModel.menuState.collectAsStateWithLifecycle()
    val cartState by cartViewModel.cartState.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = "restaurants") {
        composable("restaurants") {
            RestaurantsScreen(
                uiState = restaurantsState,
                cartItemCount = cartState.totalItemCount,
                onRestaurantClick = { r -> navController.navigate("restaurant/${r.id}") },
                onOpenCart = { navController.navigate("cart") },
                onSignOut = {
                    cartViewModel.clear()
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
                onAddItem = { rId, rName, item -> cartViewModel.addItem(rId, rName, item) },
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
            )
        }
    }
}
