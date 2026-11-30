package tn.wakelni.client.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import tn.wakelni.client.R
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.maps.ServiceAreaValidator
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.InteractiveMapCard
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.components.MapMarker
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.AddressUiState
import tn.wakelni.client.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressesScreen(
    uiState: AddressUiState,
    onBack: () -> Unit,
    onSelectAddress: (String) -> Unit,
    onSaveAddress: (Address, onSuccess: () -> Unit) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onClearError: () -> Unit,
) {
    var editingAddress by remember { mutableStateOf<Address?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Address?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.addresses_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onClearError()
                    editingAddress = null
                    showFormDialog = true
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_address))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (uiState.errorMessage != null) {
                ErrorBanner(
                    message = uiState.errorMessage,
                    modifier = Modifier.padding(WakelniSpacing.lg),
                )
            }

            when {
                uiState.isLoading -> LoadingView()
                uiState.addresses.isEmpty() -> EmptyView(
                    message = stringResource(R.string.no_addresses),
                    actionLabel = stringResource(R.string.add_address),
                    onAction = {
                        editingAddress = null
                        showFormDialog = true
                    },
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(WakelniSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                    ) {
                        items(uiState.addresses, key = { it.id }) { addr ->
                            val isSelected = uiState.selectedAddress?.id == addr.id
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectAddress(addr.id) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(WakelniSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectAddress(addr.id) },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(addr.label, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "${addr.street}, ${addr.city}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            "${addr.location.lat}, ${addr.location.lng}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingAddress = addr
                                            showFormDialog = true
                                        },
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_address))
                                    }
                                    IconButton(onClick = { deleteTarget = addr }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete_address),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        AddressFormDialog(
            initial = editingAddress,
            isSaving = uiState.isSaving,
            onDismiss = { showFormDialog = false },
            onSave = { address ->
                onSaveAddress(address) {
                    showFormDialog = false
                }
            },
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_address)) },
            text = { Text(stringResource(R.string.delete_address_confirm, toDelete.label)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAddress(toDelete.id)
                        deleteTarget = null
                    },
                ) {
                    Text(stringResource(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun AddressFormDialog(
    initial: Address?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Address) -> Unit,
) {
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var street by remember { mutableStateOf(initial?.street ?: "") }
    var city by remember { mutableStateOf(initial?.city ?: "Houmt Souk") }
    var latText by remember { mutableStateOf(initial?.location?.lat?.toString() ?: "33.88") }
    var lngText by remember { mutableStateOf(initial?.location?.lng?.toString() ?: "10.86") }
    var localError by remember { mutableStateOf<String?>(null) }

    val errFields = stringResource(R.string.error_address_fields)
    val errCoords = stringResource(R.string.error_invalid_coords)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) stringResource(R.string.add_address)
                else stringResource(R.string.edit_address),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                if (localError != null) {
                    ErrorBanner(message = localError!!)
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; localError = null },
                    label = { Text(stringResource(R.string.field_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it; localError = null },
                    label = { Text(stringResource(R.string.field_street)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localError = null },
                    label = { Text(stringResource(R.string.field_city)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it; localError = null },
                        label = { Text(stringResource(R.string.field_lat)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it; localError = null },
                        label = { Text(stringResource(R.string.field_lng)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                val currentPin = GeoLocation(
                    lat = latText.toDoubleOrNull() ?: 33.88,
                    lng = lngText.toDoubleOrNull() ?: 10.86,
                )
                val inArea = ServiceAreaValidator.isInsideDjerbaServiceArea(currentPin)
                InteractiveMapCard(
                    center = currentPin,
                    markers = listOf(
                        MapMarker(
                            id = "pin",
                            label = label.ifBlank { "Delivery Pin" },
                            location = currentPin,
                            colorHex = if (inArea) "#2F7D5B" else "#B42318",
                        ),
                    ),
                    interactiveSelection = true,
                    onLocationPicked = { picked ->
                        latText = String.format(java.util.Locale.US, "%.5f", picked.lat)
                        lngText = String.format(java.util.Locale.US, "%.5f", picked.lng)
                        localError = null
                    },
                    height = 170.dp,
                    statusBanner = if (inArea) {
                        "Tap map to set pin (Inside Djerba service area)"
                    } else {
                        "Outside Djerba 25 km service area — tap map to adjust"
                    },
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lng = lngText.toDoubleOrNull()
                    when {
                        !Validation.isValidAddressFields(label, street, city) -> localError = errFields
                        lat == null || lng == null ||
                            !Validation.isValidLatitude(lat) ||
                            !Validation.isValidLongitude(lng) -> localError = errCoords
                        else -> onSave(
                            Address(
                                id = initial?.id ?: "",
                                label = label.trim(),
                                street = street.trim(),
                                city = city.trim(),
                                location = GeoLocation(lat = lat, lng = lng),
                            ),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
    )
}

