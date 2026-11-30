package tn.wakelni.courier.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tn.wakelni.courier.R
import tn.wakelni.courier.data.model.CourierAvailability
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.ui.components.ErrorBanner
import tn.wakelni.courier.ui.components.LanguageSelector
import tn.wakelni.courier.ui.theme.WakelniSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierProfileScreen(
    profile: UserProfile,
    availability: CourierAvailability,
    isUpdatingAvailability: Boolean,
    errorMessage: String?,
    onToggleAvailability: (Boolean) -> Unit,
    onSubmitSupport: (subject: String, message: String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit,
) {
    val isOnline = availability == CourierAvailability.ONLINE
    var showSupportDialog by remember { mutableStateOf(false) }
    var supportSent by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                actions = {
                    LanguageSelector()
                    IconButton(onClick = onSignOut) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.btn_logout),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(WakelniSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WakelniSpacing.lg),
        ) {
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage)
            }

            // Availability card backed by users/{uid}.isAvailable
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(WakelniSpacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.availability_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                        Text(
                            text = if (isOnline) {
                                stringResource(R.string.availability_online_desc)
                            } else {
                                stringResource(R.string.availability_offline_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Switch(
                        checked = isOnline,
                        onCheckedChange = onToggleAvailability,
                        enabled = !isUpdatingAvailability,
                    )
                }
            }

            // Courier profile details card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(WakelniSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.account_details_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        StatusPill(
                            label = if (profile.suspended) {
                                stringResource(R.string.status_suspended)
                            } else {
                                stringResource(R.string.status_active)
                            },
                            isPositive = !profile.suspended,
                        )
                    }

                    HorizontalDivider()

                    ProfileRow(
                        icon = Icons.Default.Person,
                        label = stringResource(R.string.field_name),
                        value = profile.name.ifBlank { "-" },
                    )
                    ProfileRow(
                        icon = Icons.Default.Email,
                        label = stringResource(R.string.field_email),
                        value = profile.email.ifBlank { "-" },
                    )
                    ProfileRow(
                        icon = Icons.Default.Phone,
                        label = stringResource(R.string.field_phone),
                        value = profile.phone.ifBlank { "-" },
                    )
                    ProfileRow(
                        icon = Icons.Default.VerifiedUser,
                        label = stringResource(R.string.field_availability_status),
                        value = if (isOnline) {
                            stringResource(R.string.availability_online)
                        } else {
                            stringResource(R.string.availability_offline)
                        },
                    )
                }
            }

            if (supportSent) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Text(
                        text = "Support request submitted. Wakelni operations will follow up.",
                        modifier = Modifier.padding(WakelniSpacing.md),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            OutlinedButton(
                onClick = { showSupportDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Contact Courier Support")
            }
        }
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("Courier support request") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Courier Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = message.isNotBlank(),
                    onClick = {
                        showSupportDialog = false
                        onSubmitSupport(subject, message)
                        supportSent = true
                    },
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    isPositive: Boolean,
) {
    val bg = if (isPositive) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
    }
    val fg = if (isPositive) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = bg,
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = WakelniSpacing.md, vertical = WakelniSpacing.xs),
        )
    }
}

