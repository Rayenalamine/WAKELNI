package tn.wakelni.client.ui.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import tn.wakelni.client.R
import tn.wakelni.client.ui.components.BrandHeader
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.util.Validation

@Composable
fun RegisterScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onRegister: (name: String, email: String, phone: String, password: String, language: String) -> Unit,
    onClearMessages: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.error_required_name)
    val errEmail = stringResource(R.string.error_invalid_email)
    val errPhone = stringResource(R.string.error_required_phone)
    val errPwd = stringResource(R.string.error_invalid_password)

    val currentLang = AppCompatDelegate.getApplicationLocales()
        .toLanguageTags()
        .take(2)
        .ifEmpty { "en" }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(WakelniSpacing.xl)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandHeader()
            Spacer(modifier = Modifier.height(WakelniSpacing.xl))

            Text(
                text = stringResource(R.string.register_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.lg))

            val activeError = localError ?: errorMessage
            if (activeError != null) {
                ErrorBanner(message = activeError)
                Spacer(modifier = Modifier.height(WakelniSpacing.md))
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; localError = null; onClearMessages() },
                label = { Text(stringResource(R.string.field_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.md))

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
                value = phone,
                onValueChange = { phone = it; localError = null; onClearMessages() },
                label = { Text(stringResource(R.string.field_phone)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.md))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; localError = null; onClearMessages() },
                label = { Text(stringResource(R.string.field_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(WakelniSpacing.lg))

            Button(
                onClick = {
                    when {
                        !Validation.isNonBlank(name) -> localError = errName
                        !Validation.isValidEmail(email) -> localError = errEmail
                        !Validation.isNonBlank(phone) -> localError = errPhone
                        !Validation.isValidPassword(password) -> localError = errPwd
                        else -> onRegister(name, email, phone, password, currentLang)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.btn_sign_up))
            }

            Spacer(modifier = Modifier.height(WakelniSpacing.md))
            TextButton(onClick = onNavigateToLogin) {
                Text(stringResource(R.string.link_to_login))
            }
        }
    }
}

