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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onAddItem: (
        restaurantId: String,
        restaurantName: String,
        item: MenuItem,
        selectedOptions: List<String>,
        optionPriceDelta: Double,
        specialInstructions: String,
    ) -> Unit,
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
    var selectedCategory by remember { mutableStateOf("ALL") }
    var dishSearch by remember { mutableStateOf("") }
    val categories = remember(menuState.menuItems) {
        listOf("ALL") + menuState.menuItems.map { it.category.ifBlank { "Menu" } }.distinct()
    }
    val grouped = remember(menuState.menuItems, selectedCategory, dishSearch) {
        val term = dishSearch.trim().lowercase()
        menuState.menuItems
            .filter { item ->
                val cat = item.category.ifBlank { "Menu" }
                val matchCat = selectedCategory == "ALL" || cat == selectedCategory
                val matchSearch = term.isEmpty() ||
                    item.name.lowercase().contains(term) ||
                    item.description.lowercase().contains(term)
                matchCat && matchSearch
            }
            .groupBy { it.category.ifBlank { "Menu" } }
    }
    var selectedDish by remember { mutableStateOf<MenuItem?>(null) }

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
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp),
                                        ) {
                                            val heroUrl = rest.coverUrl?.takeIf { it.isNotBlank() }
                                                ?: rest.imageUrl?.takeIf { it.isNotBlank() }
                                            if (heroUrl != null) {
                                                AsyncImage(
                                                    model = heroUrl,
                                                    contentDescription = rest.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(Color(0xFFCF4318), Color(0xFF2F7D5B)),
                                                            ),
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = if (rest.cuisineType.contains("Pizza", ignoreCase = true)) {
                                                            Icons.Default.LocalPizza
                                                        } else {
                                                            Icons.Default.LunchDining
                                                        },
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.88f),
                                                        modifier = Modifier.size(48.dp),
                                                    )
                                                }
                                            }
                                            if (rest.qaSimulationOnly || rest.catalogStatus == "PENDING_OWNER_PERMISSION") {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFF4B942),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(WakelniSpacing.sm),
                                                ) {
                                                    Text(
                                                        text = "QA Preview • Pending Partner",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF1F1A17),
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.padding(WakelniSpacing.lg)) {
                                            Text(rest.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            if (rest.description.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                                                Text(
                                                    rest.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("${rest.prepTimeMinutes} min", style = MaterialTheme.typography.labelMedium)
                                                }
                                                Text(
                                                    text = String.format("Delivery %.3f TND", rest.deliveryFee),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.SemiBold,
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
                            item(key = "menu_filters") {
                                Column(verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm)) {
                                    OutlinedTextField(
                                        value = dishSearch,
                                        onValueChange = { dishSearch = it },
                                        placeholder = { Text("Search dishes in menu...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.xs),
                                    ) {
                                        categories.forEach { cat ->
                                            FilterChip(
                                                selected = selectedCategory == cat,
                                                onClick = { selectedCategory = cat },
                                                label = { Text(if (cat == "ALL") "All" else cat) },
                                            )
                                        }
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
                                    onSelect = { selectedDish = menuItem },
                                    onAdd = {
                                        if (menuItem.optionGroups.isNotEmpty()) {
                                            selectedDish = menuItem
                                        } else {
                                            onAddItem(restaurantId, restaurantName, menuItem, emptyList(), 0.0, "")
                                        }
                                    },
                                    onIncrement = { onIncrement(menuItem.id) },
                                    onDecrement = { onDecrement(menuItem.id) },
                                )
                            }
                        }

                        if (menuState.reviews.isNotEmpty()) {
                            item(key = "reviews_header") {
                                Text(
                                    text = "Verified Customer Reviews (${menuState.reviews.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(top = WakelniSpacing.md),
                                )
                            }
                            items(menuState.reviews, key = { "rev_${it.id}" }) { review ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(WakelniSpacing.md)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(review.clientName.ifBlank { "Customer" }, fontWeight = FontWeight.SemiBold)
                                            Text("${"★".repeat(review.rating.coerceIn(1, 5))}")
                                        }
                                        if (review.comment.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                                            Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedDish?.let { dish ->
        val selectedByGroup = remember(dish.id) { mutableStateMapOf<String, Set<String>>() }
        var notes by remember(dish.id) { mutableStateOf("") }
        val selectedLabels = dish.optionGroups.flatMap { group ->
            val pickedIds = selectedByGroup[group.id] ?: emptySet()
            group.options.filter { pickedIds.contains(it.id) }.map { it.name }
        }
        val optionDelta = dish.optionGroups.sumOf { group ->
            val pickedIds = selectedByGroup[group.id] ?: emptySet()
            group.options.filter { pickedIds.contains(it.id) }.sumOf { it.priceDelta }
        }
        val missingRequired = dish.optionGroups.any { group ->
            group.required && (selectedByGroup[group.id]?.isEmpty() != false)
        }

        AlertDialog(
            onDismissRequest = { selectedDish = null },
            title = { Text(dish.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    if (!dish.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = dish.imageUrl,
                            contentDescription = dish.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Fastfood,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Photo unavailable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (dish.description.isNotBlank()) {
                        Text(dish.description, style = MaterialTheme.typography.bodyMedium)
                    }

                    HorizontalDivider()
                    Text(
                        text = "Ingredients",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (dish.ingredientsVerified && dish.ingredients.isNotEmpty()) {
                        Text(
                            text = dish.ingredients.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Ingredients not yet verified",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = Validation.formatPriceTnd(dish.price + optionDelta),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (dish.priceConflict) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "Price unconfirmed",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (dish.priceConflict && dish.priceNote.isNotBlank()) {
                        Text(
                            text = dish.priceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    dish.optionGroups.forEach { group ->
                        HorizontalDivider()
                        Text(
                            text = group.name + if (group.required) " (Required)" else "",
                            fontWeight = FontWeight.SemiBold,
                        )
                        group.options.forEach { opt ->
                            val current = selectedByGroup[group.id] ?: emptySet()
                            val checked = current.contains(opt.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedByGroup[group.id] = if (group.maxSelect <= 1) {
                                            setOf(opt.id)
                                        } else if (checked) {
                                            current - opt.id
                                        } else if (current.size < group.maxSelect) {
                                            current + opt.id
                                        } else {
                                            current
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (group.maxSelect <= 1) {
                                    RadioButton(
                                        selected = checked,
                                        onClick = { selectedByGroup[group.id] = setOf(opt.id) },
                                    )
                                } else {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedByGroup[group.id] = if (isChecked && current.size < group.maxSelect) {
                                                current + opt.id
                                            } else {
                                                current - opt.id
                                            }
                                        },
                                    )
                                }
                                Text(opt.name, modifier = Modifier.weight(1f))
                                if (opt.priceDelta > 0.0) {
                                    Text("+${Validation.formatPriceTnd(opt.priceDelta)}")
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Special instructions (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = dish.available && !missingRequired,
                    onClick = {
                        onAddItem(restaurantId, restaurantName, dish, selectedLabels, optionDelta, notes)
                        selectedDish = null
                    },
                ) {
                    Text("Add to Cart")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDish = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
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
    onSelect: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Validation.formatPriceTnd(item.price),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (item.priceConflict) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "Price unconfirmed",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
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

