package tn.wakelni.courier

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.wakelni.courier.ui.components.LoadingView
import tn.wakelni.courier.ui.screens.CourierProfileScreen
import tn.wakelni.courier.ui.screens.LoginScreen
import tn.wakelni.courier.ui.theme.WakelniTheme
import tn.wakelni.courier.ui.viewmodel.CourierViewModel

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
    viewModel: CourierViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val profile = uiState.profile
    when {
        uiState.isInitializing -> LoadingView()
        profile == null -> LoginScreen(
            uiState = uiState,
            onSignIn = { email, password -> viewModel.signIn(email, password) },
            onResetPassword = { email -> viewModel.sendPasswordReset(email) },
            onClearError = { viewModel.clearError() },
        )
        else -> CourierProfileScreen(
            profile = profile,
            availability = uiState.availability,
            isUpdatingAvailability = uiState.isUpdatingAvailability,
            errorMessage = uiState.errorMessage,
            onToggleAvailability = { available -> viewModel.toggleAvailability(available) },
            onSignOut = { viewModel.signOut() },
        )
    }
}

