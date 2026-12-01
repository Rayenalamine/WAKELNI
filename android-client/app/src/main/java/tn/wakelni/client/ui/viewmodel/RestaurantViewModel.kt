package tn.wakelni.client.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.data.model.Restaurant
import tn.wakelni.client.data.model.Review
import tn.wakelni.client.data.model.SupportCase
import tn.wakelni.client.data.repository.RestaurantRepository

data class RestaurantsUiState(
    val isLoading: Boolean = false,
    val restaurants: List<Restaurant> = emptyList(),
    val featuredDishes: List<Pair<Restaurant, MenuItem>> = emptyList(),
    val errorMessage: String? = null,
)

data class MenuUiState(
    val isLoading: Boolean = true,
    val restaurant: Restaurant? = null,
    val menuItems: List<MenuItem> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val errorMessage: String? = null,
)

class RestaurantViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RestaurantRepository(application.applicationContext)

    private val _restaurantsState = MutableStateFlow(RestaurantsUiState())
    val restaurantsState: StateFlow<RestaurantsUiState> = _restaurantsState.asStateFlow()

    private val _menuState = MutableStateFlow(MenuUiState())
    val menuState: StateFlow<MenuUiState> = _menuState.asStateFlow()

    private var activeUid: String? = null
    private var restaurantsListJob: Job? = null
    private var menuJob: Job? = null
    private var restaurantJob: Job? = null

    /**
     * Subscribes to active restaurants ONLY when an authenticated user is bound.
     * Prevents unauthenticated startup listeners from failing with PERMISSION_DENIED.
     */
    fun bindUser(uid: String?) {
        if (uid == activeUid) return
        activeUid = uid
        restaurantsListJob?.cancel()
        restaurantJob?.cancel()
        menuJob?.cancel()

        if (uid == null) {
            _restaurantsState.value = RestaurantsUiState(isLoading = false)
            _menuState.value = MenuUiState(isLoading = false)
            return
        }

        _restaurantsState.value = RestaurantsUiState(isLoading = true)
        restaurantsListJob = viewModelScope.launch {
            repository.observeActiveRestaurants().collect { result ->
                result.fold(
                    onSuccess = { list ->
                        _restaurantsState.value = _restaurantsState.value.copy(
                            isLoading = false,
                            restaurants = list,
                            errorMessage = null,
                        )
                        viewModelScope.launch {
                            val dishes = repository.fetchFeaturedDishes(list)
                            _restaurantsState.value = _restaurantsState.value.copy(featuredDishes = dishes)
                        }
                    },
                    onFailure = { err ->
                        _restaurantsState.value = RestaurantsUiState(
                            isLoading = false,
                            restaurants = emptyList(),
                            errorMessage = err.localizedMessage ?: "Failed to load restaurants",
                        )
                    },
                )
            }
        }
    }

    fun loadRestaurantMenu(restaurantId: String) {
        if (activeUid == null) return
        restaurantJob?.cancel()
        menuJob?.cancel()
        _menuState.value = MenuUiState(isLoading = true)

        restaurantJob = viewModelScope.launch {
            repository.observeRestaurant(restaurantId).collect { result ->
                result.onSuccess { r ->
                    _menuState.value = _menuState.value.copy(restaurant = r)
                }
            }
        }

        menuJob = viewModelScope.launch {
            repository.observeMenuItems(restaurantId).collect { result ->
                result.fold(
                    onSuccess = { items ->
                        _menuState.value = _menuState.value.copy(
                            isLoading = false,
                            menuItems = items,
                            errorMessage = null,
                        )
                    },
                    onFailure = { err ->
                        _menuState.value = _menuState.value.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load menu",
                        )
                    },
                )
            }
        }

        viewModelScope.launch {
            repository.observeReviews(restaurantId).collect { result ->
                result.onSuccess { rev ->
                    _menuState.value = _menuState.value.copy(reviews = rev)
                }
            }
        }
    }

    fun toggleFavorite(uid: String, restaurantId: String, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavoriteRestaurant(uid, restaurantId, !currentlyFavorite)
        }
    }

    fun submitReview(
        orderId: String,
        restaurantId: String,
        clientId: String,
        clientName: String,
        rating: Int,
        comment: String,
        onDone: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.submitReview(
                Review(
                    orderId = orderId,
                    restaurantId = restaurantId,
                    clientId = clientId,
                    clientName = clientName,
                    rating = rating,
                    comment = comment,
                ),
            )
            onDone(res)
        }
    }

    fun submitSupportCase(
        orderId: String?,
        restaurantId: String?,
        reporterUid: String,
        subject: String,
        message: String,
        onDone: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.submitSupportCase(
                SupportCase(
                    orderId = orderId,
                    restaurantId = restaurantId,
                    reporterUid = reporterUid,
                    reporterRole = "CLIENT",
                    subject = subject,
                    message = message,
                ),
            )
            onDone(res)
        }
    }
}
