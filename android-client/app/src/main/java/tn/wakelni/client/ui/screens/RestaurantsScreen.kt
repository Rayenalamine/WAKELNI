package tn.wakelni.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tn.wakelni.client.R
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.data.model.Restaurant
import tn.wakelni.client.maps.ServiceAreaValidator
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.InteractiveMapCard
import tn.wakelni.client.ui.components.LanguageSelector
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.components.MapMarker
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.RestaurantsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantsScreen(
    uiState: RestaurantsUiState,
    cartItemCount: Int,
    favoriteIds: Set<String> = emptySet(),
    recentRestaurantIds: Set<String> = emptySet(),
    onToggleFavorite: (restaurantId: String, currentlyFavorite: Boolean) -> Unit = { _, _ -> },
    onRestaurantClick: (Restaurant) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenCart: () -> Unit,
    onSignOut: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var sortByOpenFirst by remember { mutableStateOf(true) }
    var showMapView by remember { mutableStateOf(false) }

    val cuisines = remember(uiState.restaurants) {
        uiState.restaurants
            .mapNotNull { it.cuisineType.trim().takeIf { c -> c.isNotEmpty() } }
            .distinct()
            .sorted()
    }

    val filtered = remember(uiState.restaurants, search, selectedFilter, sortByOpenFirst, favoriteIds, recentRestaurantIds) {
        val term = search.trim().lowercase()
        val base = uiState.restaurants.filter { r ->
            val matchesSearch = term.isEmpty() ||
                r.name.lowercase().contains(term) ||
                r.description.lowercase().contains(term) ||
                r.address.lowercase().contains(term) ||
                r.cuisineType.lowercase().contains(term)
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "FAVORITES" -> favoriteIds.contains(r.id)
                "RECENT" -> recentRestaurantIds.contains(r.id)
                "OPEN" -> !r.isTemporarilyClosed
                else -> r.cuisineType.equals(selectedFilter, ignoreCase = true)
            }
            matchesSearch && matchesFilter
        }
        if (sortByOpenFirst) {
            base.sortedWith(compareBy<Restaurant> { it.isTemporarilyClosed }.thenBy { it.prepTimeMinutes }.thenBy { it.name.lowercase() })
        } else {
            base.sortedBy { it.name.lowercase() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.restaurants_title)) },
                actions = {
                    LanguageSelector()
                    IconButton(onClick = onOpenOrders) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = stringResource(R.string.orders_title),
                        )
                    }
                    IconButton(onClick = onOpenAddresses) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = stringResource(R.string.addresses_title),
                        )
                    }
                    IconButton(onClick = onOpenCart) {
                        BadgedBox(
                            badge = {
                                if (cartItemCount > 0) {
                                    Badge { Text(cartItemCount.toString()) }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = stringResource(R.string.cart_title),
                            )
                        }
                    }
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
                .padding(padding),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.search_restaurants_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
            ) {
                val baseFilters = listOf(
                    "ALL" to "All",
                    "OPEN" to "Open Now",
                    "FAVORITES" to "Favorites",
                    "RECENT" to "Recent",
                ) + cuisines.map { it to it }
                baseFilters.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                    )
                }
                AssistChip(
                    onClick = { sortByOpenFirst = !sortByOpenFirst },
                    label = { Text(if (sortByOpenFirst) "Sort: Fast & Open" else "Sort: A–Z") },
                )
                FilterChip(
                    selected = showMapView,
                    onClick = { showMapView = !showMapView },
                    label = { Text(if (showMapView) "List View" else "Map View") },
                )
            }

            if (showMapView && filtered.isNotEmpty()) {
                val markers = filtered.map { r ->
                    MapMarker(
                        id = r.id,
                        label = r.name,
                        location = r.location,
                        colorHex = if (r.isTemporarilyClosed) "#6B7280" else "#CF4318",
                    )
                }
                InteractiveMapCard(
                    center = filtered.firstOrNull()?.location ?: ServiceAreaValidator.DJERBA_CENTER,
                    markers = markers,
                    height = 240.dp,
                    statusBanner = "Djerba & Zarzis · ${filtered.size} restaurants on map",
                    modifier = Modifier.padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                )
            }

            if (uiState.errorMessage != null) {
                ErrorBanner(
                    message = uiState.errorMessage,
                    modifier = Modifier.padding(horizontal = WakelniSpacing.lg),
                )
            }

            when {
                uiState.isLoading -> LoadingView()
                filtered.isEmpty() -> EmptyView(message = stringResource(R.string.no_restaurants_found))
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 300.dp),
                        contentPadding = PaddingValues(WakelniSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WakelniSpacing.lg),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "hero_banner") {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(WakelniSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(WakelniSpacing.xs),
                                ) {
                                    Text(
                                        text = "Wakelni · Djerba Delivery",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Fresh local kitchens, delivered to your door",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = "Pay easily with Cash on Delivery · Real-time order tracking",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        items(filtered, key = { it.id }) { restaurant ->
                            RestaurantItemCard(
                                restaurant = restaurant,
                                isFavorite = favoriteIds.contains(restaurant.id),
                                onToggleFavorite = { onToggleFavorite(restaurant.id, favoriteIds.contains(restaurant.id)) },
                                onClick = { onRestaurantClick(restaurant) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantItemCard(
    restaurant: Restaurant,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column {
            Box {
                val heroUrl = restaurant.coverUrl?.takeIf { it.isNotBlank() } ?: restaurant.imageUrl
                if (!heroUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = heroUrl,
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }

            Column(modifier = Modifier.padding(WakelniSpacing.lg)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = restaurant.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (restaurant.isTemporarilyClosed) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = if (restaurant.isTemporarilyClosed) "Paused" else "Open · ${restaurant.prepTimeMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (restaurant.cuisineType.isNotBlank() || restaurant.reviewCount > 0) {
                    Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (restaurant.cuisineType.isNotBlank()) {
                            Text(
                                text = restaurant.cuisineType,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (restaurant.reviewCount > 0 && restaurant.averageRating != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = " ${String.format(java.util.Locale.US, "%.1f", restaurant.averageRating)} (${restaurant.reviewCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
                if (restaurant.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                    Text(
                        text = restaurant.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = restaurant.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = restaurant.openingHours,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

