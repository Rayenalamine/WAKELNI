package tn.wakelni.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tn.wakelni.client.R
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.CartState
import tn.wakelni.client.ui.viewmodel.MenuUiState
import tn.wakelni.client.util.Validation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    restaurantId: String,
    menuState: MenuUiState,
    cartState: CartState,
    onLoadMenu: (String) -> Unit,
    onBack: () -> Unit,
    onAddItem: (restaurantId: String, restaurantName: String, item: MenuItem) -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onConfirmSwitch: () -> Unit,
    onDismissSwitch: () -> Unit,
    onOpenCart: () -> Unit,
) {
    LaunchedEffect(restaurantId) {
        onLoadMenu(restaurantId)
    }

    val restaurantName = menuState.restaurant?.name ?: ""
    val grouped = remember(menuState.menuItems) {
        menuState.menuItems.groupBy { it.category.ifBlank { "Menu" } }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(restaurantName.ifBlank { stringResource(R.string.restaurants_title) }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenCart) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = stringResource(R.string.cart_title))
                    }
                },
            )
        },
        bottomBar = {
            if (cartState.items.isNotEmpty()) {
                Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(WakelniSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.cart_items_count, cartState.totalItemCount),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = Validation.formatPriceTnd(cartState.subtotal),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(onClick = onOpenCart) {
                            Text(stringResource(R.string.cart_title))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (menuState.errorMessage != null) {
                ErrorBanner(
                    message = menuState.errorMessage,
                    modifier = Modifier.padding(WakelniSpacing.lg),
                )
            }

            when {
                menuState.isLoading -> LoadingView()
                menuState.menuItems.isEmpty() -> EmptyView(message = stringResource(R.string.menu_empty))
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(WakelniSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        menuState.restaurant?.let { rest ->
                            item(key = "header") {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(WakelniSpacing.lg)) {
                                        Text(rest.name, style = MaterialTheme.typography.headlineMedium)
                                        if (rest.description.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                                            Text(
                                                rest.description,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                                        Text(
                                            "${rest.address} • ${rest.openingHours} • ${rest.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        grouped.forEach { (category, items) ->
                            item(key = "cat_$category") {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(top = WakelniSpacing.sm),
                                )
                            }
                            items(items, key = { it.id }) { menuItem ->
                                val qtyInCart = if (cartState.restaurantId == restaurantId) {
                                    cartState.items.find { it.menuItem.id == menuItem.id }?.quantity ?: 0
                                } else {
                                    0
                                }

                                MenuItemRow(
                                    item = menuItem,
                                    quantityInCart = qtyInCart,
                                    onAdd = { onAddItem(restaurantId, restaurantName, menuItem) },
                                    onIncrement = { onIncrement(menuItem.id) },
                                    onDecrement = { onDecrement(menuItem.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pending = cartState.pendingSwitch
    if (pending != null) {
        AlertDialog(
            onDismissRequest = onDismissSwitch,
            title = { Text(stringResource(R.string.cart_switch_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.cart_switch_message,
                        cartState.restaurantName ?: "",
                        pending.targetRestaurantName,
                    ),
                )
            },
            confirmButton = {
                Button(onClick = onConfirmSwitch) {
                    Text(stringResource(R.string.btn_replace_cart))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSwitch) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun MenuItemRow(
    item: MenuItem,
    quantityInCart: Int,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(WakelniSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!item.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Fastfood,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(WakelniSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleLarge)
                if (item.description.isNotBlank()) {
                    Text(
                        item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                Text(
                    text = Validation.formatPriceTnd(item.price),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.width(WakelniSpacing.sm))

            if (!item.available) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = stringResource(R.string.item_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else if (quantityInCart > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrement) {
                        Icon(Icons.Default.Remove, contentDescription = null)
                    }
                    Text(
                        text = quantityInCart.toString(),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onIncrement) {
                        Icon(Icons.Default.Add, contentDescription = null)
                    }
                }
            } else {
                Button(onClick = onAdd) {
                    Text(stringResource(R.string.btn_add_to_cart))
                }
            }
        }
    }
}

