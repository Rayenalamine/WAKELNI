package tn.wakelni.courier.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tn.wakelni.courier.R
import tn.wakelni.courier.ui.components.BrandHeader
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.LanguageSelector
import tn.wakelni.courier.ui.theme.WakelniSpacing
import tn.wakelni.courier.ui.viewmodel.CourierUiState
import tn.wakelni.courier.util.QaEnvironment
import tn.wakelni.courier.util.Validation

@Composable
fun LoginScreen(
    uiState: CourierUiState,
    onSignIn: (String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onClearError: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val invalidEmailErr = stringResource(R.string.error_invalid_email)
    val invalidPasswordErr = stringResource(R.string.error_invalid_password)

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(WakelniSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                LanguageSelector()
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.xl))
            BrandHeader()
            Spacer(modifier = Modifier.height(WakelniSpacing.xl))

            Text(
                text = stringResource(R.string.login_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.md))

            val displayedError = localError ?: uiState.errorMessage
            if (!displayedError.isNullOrBlank()) {
                ErrorBanner(message = displayedError)
                Spacer(modifier = Modifier.height(WakelniSpacing.md))
            }

            if (uiState.resetSuccess) {
                Text(
                    text = stringResource(R.string.msg_reset_sent),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = WakelniSpacing.md),
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    localError = null
                    onClearError()
                },
                label = { Text(stringResource(R.string.field_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.md))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                    onClearError()
                },
                label = { Text(stringResource(R.string.field_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { showResetDialog = true }) {
                    Text(stringResource(R.string.btn_forgot_password))
                }
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.md))
            Button(
                onClick = {
                    when {
                        !Validation.isValidEmail(email) -> localError = invalidEmailErr
                        !Validation.isValidPassword(password) -> localError = invalidPasswordErr
                        else -> onSignIn(email, password)
                    }
                },
                enabled = !uiState.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (uiState.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.btn_sign_in))
                }
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.lg))
            Text(
                text = stringResource(R.string.courier_invite_only_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(WakelniSpacing.lg))
            val context = LocalContext.current
            val isEmulator = remember { QaEnvironment.isEmulatorEnabled(context) }
            var hostInput by remember { mutableStateOf(QaEnvironment.getEmulatorHost(context)) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(WakelniSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEmulator) "QA Emulator Mode (Active)" else "QA Emulator Mode",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isEmulator) "Connected to $hostInput:9099 / 8090" else "Production Firebase (wakelni-c6fbd)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = isEmulator,
                            onCheckedChange = { checked ->
                                (context as? Activity)?.let { act ->
                                    QaEnvironment.setEmulatorEnabled(act, checked, hostInput)
                                }
                            },
                        )
                    }
                    if (!isEmulator) {
                        Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it },
                            label = { Text("Emulator Host (127.0.0.1 via adb reverse or PC LAN IP)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_password_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.reset_password_desc))
                    Spacer(modifier = Modifier.height(WakelniSpacing.md))
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(stringResource(R.string.field_email)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (Validation.isValidEmail(resetEmail)) {
                            onResetPassword(resetEmail)
                            showResetDialog = false
                        }
                    },
                ) {
                    Text(stringResource(R.string.btn_send_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

