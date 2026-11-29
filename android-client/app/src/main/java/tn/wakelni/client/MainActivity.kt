package tn.wakelni.client

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.screens.ClientHomePlaceholderScreen
import tn.wakelni.client.ui.screens.LoginScreen
import tn.wakelni.client.ui.screens.RegisterScreen
import tn.wakelni.client.ui.theme.WakelniTheme
import tn.wakelni.client.ui.viewmodel.AuthViewModel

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
private fun WakelniClientRoot(authViewModel: AuthViewModel = viewModel()) {
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    if (state.isInitializing) {
        LoadingView()
        return
    }

    val currentProfile = state.profile
    if (currentProfile != null) {
        ClientHomePlaceholderScreen(
            profile = currentProfile,
            onSignOut = { authViewModel.signOut() },
        )
        return
    }

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                isBusy = state.isBusy,
                errorMessage = state.errorMessage,
                resetSuccess = state.resetSuccess,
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
                isBusy = state.isBusy,
                errorMessage = state.errorMessage,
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
}

