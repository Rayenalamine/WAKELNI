package tn.wakelni.client.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import tn.wakelni.client.R
import tn.wakelni.client.ui.components.BrandHeader
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.LanguageSelector
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.util.QaEnvironment
import tn.wakelni.client.util.Validation

@Composable
fun LoginScreen(
    isBusy: Boolean,
    errorMessage: String?,
    resetSuccess: Boolean,
    onSignIn: (email: String, password: String) -> Unit,
    onSendReset: (email: String) -> Unit,
    onClearMessages: () -> Unit,
    onNavigateToRegister: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val invalidEmailMsg = stringResource(R.string.error_invalid_email)
    val invalidPasswordMsg = stringResource(R.string.error_invalid_password)

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(WakelniSpacing.xl)
                .verticalScroll(rememberScrollState()),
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
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.lg))

            val activeError = localError ?: errorMessage
            if (activeError != null) {
                ErrorBanner(message = activeError)
                Spacer(modifier = Modifier.height(WakelniSpacing.md))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; localError = null; onClearMessages() },
                label = { Text(stringResource(R.string.field_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.md))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; localError = null; onClearMessages() },
                label = { Text(stringResource(R.string.field_password)) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { onClearMessages(); showResetDialog = true }) {
                    Text(stringResource(R.string.btn_forgot_password))
                }
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.sm))

            Button(
                onClick = {
                    when {
                        !Validation.isValidEmail(email) -> localError = invalidEmailMsg
                        !Validation.isValidPassword(password) -> localError = invalidPasswordMsg
                        else -> onSignIn(email, password)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.btn_sign_in))
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.md))
            TextButton(onClick = onNavigateToRegister) {
                Text(stringResource(R.string.link_to_register))
            }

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
        ForgotPasswordDialog(
            initialEmail = email,
            isBusy = isBusy,
            resetSuccess = resetSuccess,
            errorMessage = errorMessage,
            onSendReset = onSendReset,
            onDismiss = {
                onClearMessages()
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    isBusy: Boolean,
    resetSuccess: Boolean,
    errorMessage: String?,
    onSendReset: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var resetEmail by remember { mutableStateOf(initialEmail) }
    var localError by remember { mutableStateOf<String?>(null) }
    val invalidEmailMsg = stringResource(R.string.error_invalid_email)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reset_password_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.reset_password_desc),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.md))
                val activeError = localError ?: errorMessage
                if (activeError != null) {
                    ErrorBanner(message = activeError)
                    Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                }
                if (resetSuccess) {
                    Text(
                        text = stringResource(R.string.msg_reset_sent),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                }
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it; localError = null },
                    label = { Text(stringResource(R.string.field_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!Validation.isValidEmail(resetEmail)) {
                        localError = invalidEmailMsg
                    } else {
                        onSendReset(resetEmail)
                    }
                },
                enabled = !isBusy,
            ) {
                Text(stringResource(R.string.btn_send_reset))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
    )
}

