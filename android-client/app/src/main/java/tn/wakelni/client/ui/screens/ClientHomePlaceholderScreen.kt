package tn.wakelni.client.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import tn.wakelni.client.R
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.ui.components.LanguageSelector
import tn.wakelni.client.ui.theme.WakelniSpacing

/**
 * Verified CLIENT home placeholder for Phase C1.
 * Will be replaced by the Restaurants Browse & Cart flow in Phase C2.
 */
@Composable
fun ClientHomePlaceholderScreen(
    profile: UserProfile,
    onSignOut: () -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(WakelniSpacing.xl),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                LanguageSelector()
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.xl))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(WakelniSpacing.xl)) {
                    Text(
                        text = stringResource(R.string.home_welcome, profile.name),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                    Text(
                        text = stringResource(R.string.home_phase_c1_ready),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(WakelniSpacing.lg))
                    Button(onClick = onSignOut) {
                        Text(stringResource(R.string.btn_logout))
                    }
                }
            }
        }
    }
}

