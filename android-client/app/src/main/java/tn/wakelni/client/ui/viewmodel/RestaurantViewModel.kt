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
import tn.wakelni.client.data.repository.RestaurantRepository

data class RestaurantsUiState(
    val isLoading: Boolean = true,
    val restaurants: List<Restaurant> = emptyList(),
    val errorMessage: String? = null,
)

data class MenuUiState(
    val isLoading: Boolean = true,
    val restaurant: Restaurant? = null,
    val menuItems: List<MenuItem> = emptyList(),
    val errorMessage: String? = null,
)

class RestaurantViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RestaurantRepository(application.applicationContext)

    private val _restaurantsState = MutableStateFlow(RestaurantsUiState())
    val restaurantsState: StateFlow<RestaurantsUiState> = _restaurantsState.asStateFlow()

    private val _menuState = MutableStateFlow(MenuUiState())
    val menuState: StateFlow<MenuUiState> = _menuState.asStateFlow()

    private var menuJob: Job? = null
    private var restaurantJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeActiveRestaurants().collect { result ->
                result.fold(
                    onSuccess = { list ->
                        _restaurantsState.value = RestaurantsUiState(
                            isLoading = false,
                            restaurants = list,
                            errorMessage = null,
                        )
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
    }
}

