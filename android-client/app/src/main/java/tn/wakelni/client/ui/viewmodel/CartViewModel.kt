package tn.wakelni.client.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToLong
import tn.wakelni.client.data.model.MenuItem

data class CartItem(
    val menuItem: MenuItem,
    val quantity: Int,
)

data class PendingRestaurantSwitch(
    val targetRestaurantId: String,
    val targetRestaurantName: String,
    val item: MenuItem,
)

data class CartState(
    val restaurantId: String? = null,
    val restaurantName: String? = null,
    val items: List<CartItem> = emptyList(),
    val pendingSwitch: PendingRestaurantSwitch? = null,
) {
    val totalItemCount: Int
        get() = items.sumOf { it.quantity }

    val subtotal: Double
        get() {
            val raw = items.sumOf { it.menuItem.price * it.quantity }
            return (raw * 1000.0).roundToLong() / 1000.0
        }
}

/**
 * Pure cart state transitions, shared by CartViewModel and JVM unit tests.
 * Enforces:
 * - Unavailable items cannot be added.
 * - Single-restaurant cart rule (prompts before replacing items from another restaurant).
 */
object CartReducer {
    fun addItem(
        state: CartState,
        restaurantId: String,
        restaurantName: String,
        item: MenuItem,
    ): CartState {
        if (!item.available) return state

        if (state.restaurantId != null && state.restaurantId != restaurantId && state.items.isNotEmpty()) {
            return state.copy(
                pendingSwitch = PendingRestaurantSwitch(
                    targetRestaurantId = restaurantId,
                    targetRestaurantName = restaurantName,
                    item = item,
                ),
            )
        }

        val existing = state.items.find { it.menuItem.id == item.id }
        val updatedItems = if (existing != null) {
            state.items.map {
                if (it.menuItem.id == item.id) it.copy(quantity = it.quantity + 1) else it
            }
        } else {
            state.items + CartItem(menuItem = item, quantity = 1)
        }

        return state.copy(
            restaurantId = restaurantId,
            restaurantName = restaurantName,
            items = updatedItems,
            pendingSwitch = null,
        )
    }

    fun confirmRestaurantSwitch(state: CartState): CartState {
        val pending = state.pendingSwitch ?: return state
        if (!pending.item.available) return state.copy(pendingSwitch = null)
        return CartState(
            restaurantId = pending.targetRestaurantId,
            restaurantName = pending.targetRestaurantName,
            items = listOf(CartItem(menuItem = pending.item, quantity = 1)),
            pendingSwitch = null,
        )
    }

    fun dismissRestaurantSwitch(state: CartState): CartState = state.copy(pendingSwitch = null)

    fun incrementQuantity(state: CartState, menuItemId: String): CartState {
        val updated = state.items.map {
            if (it.menuItem.id == menuItemId) it.copy(quantity = it.quantity + 1) else it
        }
        return state.copy(items = updated)
    }

    fun decrementQuantity(state: CartState, menuItemId: String): CartState {
        val updated = state.items.mapNotNull {
            if (it.menuItem.id == menuItemId) {
                val nextQty = it.quantity - 1
                if (nextQty > 0) it.copy(quantity = nextQty) else null
            } else {
                it
            }
        }
        return if (updated.isEmpty()) CartState() else state.copy(items = updated)
    }

    fun removeItem(state: CartState, menuItemId: String): CartState {
        val updated = state.items.filterNot { it.menuItem.id == menuItemId }
        return if (updated.isEmpty()) CartState() else state.copy(items = updated)
    }

    fun clear(): CartState = CartState()
}

class CartViewModel : ViewModel() {
    private val _cartState = MutableStateFlow(CartState())
    val cartState: StateFlow<CartState> = _cartState.asStateFlow()

    fun addItem(restaurantId: String, restaurantName: String, item: MenuItem) {
        _cartState.value = CartReducer.addItem(_cartState.value, restaurantId, restaurantName, item)
    }

    fun confirmRestaurantSwitch() {
        _cartState.value = CartReducer.confirmRestaurantSwitch(_cartState.value)
    }

    fun dismissRestaurantSwitch() {
        _cartState.value = CartReducer.dismissRestaurantSwitch(_cartState.value)
    }

    fun increment(menuItemId: String) {
        _cartState.value = CartReducer.incrementQuantity(_cartState.value, menuItemId)
    }

    fun decrement(menuItemId: String) {
        _cartState.value = CartReducer.decrementQuantity(_cartState.value, menuItemId)
    }

    fun remove(menuItemId: String) {
        _cartState.value = CartReducer.removeItem(_cartState.value, menuItemId)
    }

    fun clear() {
        _cartState.value = CartReducer.clear()
    }
}

