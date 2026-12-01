package tn.wakelni.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tn.wakelni.client.R
import tn.wakelni.client.data.model.Address
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.Restaurant
import tn.wakelni.client.ui.components.EmptyView
import tn.wakelni.client.ui.components.ErrorBanner
import tn.wakelni.client.ui.components.InteractiveMapCard
import tn.wakelni.client.ui.components.LanguageSelector
import tn.wakelni.client.ui.components.LoadingView
import tn.wakelni.client.ui.components.MapMarker
import tn.wakelni.client.ui.theme.WakelniSpacing
import tn.wakelni.client.ui.viewmodel.RestaurantsUiState

private data class FoodCategoryItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

private data class PromoBannerItem(
    val title: String,
    val subtitle: String,
    val badge: String,
    val startColor: Color,
    val endColor: Color,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantsScreen(
    uiState: RestaurantsUiState,
    cartItemCount: Int,
    selectedAddress: Address? = null,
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
    var showMapView by remember { mutableStateOf(false) }

    val categories = remember {
        listOf(
            FoodCategoryItem("ALL", "All", Icons.Default.Restaurant),
            FoodCategoryItem("Burgers", "Burgers", Icons.Default.LunchDining),
            FoodCategoryItem("Pizza", "Pizza", Icons.Default.LocalPizza),
            FoodCategoryItem("FAVORITES", "Favorites", Icons.Default.Favorite),
            FoodCategoryItem("OPEN", "Open Now", Icons.Default.Schedule),
            FoodCategoryItem("RECENT", "Recent", Icons.Default.Fastfood),
        )
    }

    val promos = remember {
        listOf(
            PromoBannerItem(
                title = "Djerba Express Delivery",
                subtitle = "Cash on Delivery • Real-time courier tracking",
                badge = "WAKELNI",
                startColor = Color(0xFFCF4318),
                endColor = Color(0xFFE87A42),
            ),
            PromoBannerItem(
                title = "10% Off First Order",
                subtitle = "Use code WAKELNI10 at checkout (min 10 TND)",
                badge = "PROMO",
                startColor = Color(0xFF2F7D5B),
                endColor = Color(0xFF4AA87D),
            ),
            PromoBannerItem(
                title = "Fresh Local Favorites",
                subtitle = "Verified menus & transparent pricing",
                badge = "DJERBA",
                startColor = Color(0xFF2B211B),
                endColor = Color(0xFF5A4336),
            ),
        )
    }

    val filteredRestaurants = remember(uiState.restaurants, search, selectedFilter, favoriteIds, recentRestaurantIds) {
        val term = search.trim().lowercase()
        val matchingRestIdsFromDishes = if (term.isNotEmpty()) {
            uiState.featuredDishes
                .filter { (_, item) ->
                    item.name.lowercase().contains(term) ||
                        item.description.lowercase().contains(term) ||
                        item.category.lowercase().contains(term)
                }
                .map { (rest, _) -> rest.id }
                .toSet()
        } else {
            emptySet()
        }

        uiState.restaurants.filter { r ->
            val matchesSearch = term.isEmpty() ||
                r.name.lowercase().contains(term) ||
                r.description.lowercase().contains(term) ||
                r.address.lowercase().contains(term) ||
                r.cuisineType.lowercase().contains(term) ||
                matchingRestIdsFromDishes.contains(r.id)
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "FAVORITES" -> favoriteIds.contains(r.id)
                "RECENT" -> recentRestaurantIds.contains(r.id)
                "OPEN" -> !r.isTemporarilyClosed
                else -> r.cuisineType.equals(selectedFilter, ignoreCase = true)
            }
            matchesSearch && matchesFilter
        }.sortedWith(compareBy<Restaurant> { it.isTemporarilyClosed }.thenBy { it.prepTimeMinutes }.thenBy { it.name.lowercase() })
    }

    val filteredDishes = remember(uiState.featuredDishes, search, selectedFilter) {
        val term = search.trim().lowercase()
        uiState.featuredDishes.filter { (rest, item) ->
            val matchesSearch = term.isEmpty() ||
                item.name.lowercase().contains(term) ||
                item.description.lowercase().contains(term) ||
                rest.name.lowercase().contains(term)
            val matchesCat = when (selectedFilter) {
                "ALL", "OPEN", "FAVORITES", "RECENT" -> true
                else -> rest.cuisineType.equals(selectedFilter, ignoreCase = true) ||
                    item.category.contains(selectedFilter, ignoreCase = true)
            }
            matchesSearch && matchesCat
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAddresses)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = "WAKELNI • Deliver to",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = selectedAddress?.let { "${it.label} · ${it.street}" }
                                    ?: "Choose delivery address",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                actions = {
                    LanguageSelector()
                    IconButton(onClick = onOpenOrders) {
                        Icon(
                            Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = stringResource(R.string.orders_title),
                        )
                    }
                    IconButton(onClick = onOpenCart) {
                        BadgedBox(
                            badge = {
                                if (cartItemCount > 0) {
                                    Badge { Text("$cartItemCount") }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = stringResource(R.string.cart_title),
                            )
                        }
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out",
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
            // Search & Map Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search restaurants, burgers, pizzas...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showMapView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showMapView = !showMapView },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showMapView) Icons.Default.ViewList else Icons.Default.Map,
                            contentDescription = "Toggle map",
                            tint = if (showMapView) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.errorMessage != null) {
                ErrorBanner(
                    message = uiState.errorMessage,
                    modifier = Modifier.padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                )
            }

            if (uiState.isLoading) {
                LoadingView()
                return@Column
            }

            if (showMapView) {
                val mapMarkers = remember(filteredRestaurants, selectedAddress) {
                    buildList {
                        filteredRestaurants
                            .filter { it.location.lat != 0.0 && it.location.lng != 0.0 }
                            .forEach { rest ->
                                add(
                                    MapMarker(
                                        id = rest.id,
                                        label = "${rest.name} (~${rest.prepTimeMinutes} min)",
                                        location = rest.location,
                                        colorHex = "#CF4318",
                                    ),
                                )
                            }
                        selectedAddress?.let { addr ->
                            if (addr.location.lat != 0.0 && addr.location.lng != 0.0) {
                                add(
                                    MapMarker(
                                        id = "customer_addr",
                                        label = "Deliver to: ${addr.label}",
                                        location = addr.location,
                                        colorHex = "#2F7D5B",
                                    ),
                                )
                            }
                        }
                    }
                }
                val center = filteredRestaurants.firstOrNull { it.location.lat != 0.0 }?.location
                    ?: selectedAddress?.location?.takeIf { it.lat != 0.0 }
                    ?: GeoLocation(33.8758, 10.8575)

                Box(modifier = Modifier.padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.sm)) {
                    InteractiveMapCard(
                        center = center,
                        markers = mapMarkers,
                        height = 380.dp,
                        statusBanner = "${filteredRestaurants.size} restaurant(s) on Djerba map • OpenStreetMap",
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = WakelniSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
            ) {
                // Promo Banners Carousel
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = WakelniSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                    ) {
                        items(promos) { promo ->
                            PromoBannerCard(promo = promo)
                        }
                    }
                }

                // Food Categories Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = WakelniSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.sm),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedFilter == cat.id,
                                onClick = { selectedFilter = cat.id },
                                leadingIcon = {
                                    Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(cat.label) },
                            )
                        }
                    }
                }

                // Recommended Dishes Carousel
                if (filteredDishes.isNotEmpty()) {
                    item {
                        Column {
                            Text(
                                text = "Recommended Dishes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = WakelniSpacing.lg),
                                horizontalArrangement = Arrangement.spacedBy(WakelniSpacing.md),
                            ) {
                                items(filteredDishes, key = { (r, item) -> "${r.id}_${item.id}" }) { (restaurant, dish) ->
                                    RecommendedDishCard(
                                        restaurant = restaurant,
                                        dish = dish,
                                        onClick = { onRestaurantClick(restaurant) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Header for Restaurants
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WakelniSpacing.lg, vertical = WakelniSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (selectedFilter == "ALL") "Popular Restaurants" else "Filtered Restaurants",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${filteredRestaurants.size} available",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (filteredRestaurants.isEmpty()) {
                    item {
                        EmptyView(
                            message = "No matching restaurants found",
                        )
                    }
                } else {
                    items(filteredRestaurants, key = { it.id }) { restaurant ->
                        Box(modifier = Modifier.padding(horizontal = WakelniSpacing.lg)) {
                            FoodRestaurantCard(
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
private fun PromoBannerCard(promo: PromoBannerItem) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(280.dp)
            .height(112.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(promo.startColor, promo.endColor)))
                .padding(WakelniSpacing.lg),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.22f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = promo.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Column {
                    Text(
                        text = promo.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = promo.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedDishCard(
    restaurant: Restaurant,
    dish: MenuItem,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column {
            val dishImage = dish.imageUrl?.takeIf { it.isNotBlank() }
            if (dishImage != null) {
                AsyncImage(
                    model = dishImage,
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (dish.category.contains("Pizza", ignoreCase = true)) {
                            Icons.Default.LocalPizza
                        } else {
                            Icons.Default.LunchDining
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(WakelniSpacing.md)) {
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = restaurant.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = String.format("%.3f TND", dish.price),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (dish.priceConflict) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Unconfirmed",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodRestaurantCard(
    restaurant: Restaurant,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                val heroUrl = restaurant.coverUrl?.takeIf { it.isNotBlank() }
                    ?: restaurant.imageUrl?.takeIf { it.isNotBlank() }
                if (heroUrl != null) {
                    AsyncImage(
                        model = heroUrl,
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFFCF4318).copy(alpha = 0.85f),
                                        Color(0xFF2F7D5B).copy(alpha = 0.85f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (restaurant.cuisineType.contains("Pizza", ignoreCase = true)) {
                                Icons.Default.LocalPizza
                            } else {
                                Icons.Default.LunchDining
                            },
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(54.dp),
                        )
                    }
                }

                // Top badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(WakelniSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        ) {
                            Text(
                                text = restaurant.cuisineType.ifBlank { "Food" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (restaurant.qaSimulationOnly || restaurant.catalogStatus == "PENDING_OWNER_PERMISSION") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF4B942),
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

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.size(34.dp),
                    ) {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Bottom-right prep time pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(WakelniSpacing.sm),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${restaurant.prepTimeMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(WakelniSpacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = restaurant.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (restaurant.averageRating != null && restaurant.reviewCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFF4B942),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format("%.1f (%d)", restaurant.averageRating, restaurant.reviewCount),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (restaurant.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = restaurant.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(WakelniSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.DeliveryDining,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = String.format("Delivery %.3f TND", restaurant.deliveryFee),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (restaurant.isTemporarilyClosed) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = if (restaurant.isTemporarilyClosed) "Temporarily Closed" else "Open",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
