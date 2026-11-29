package tn.wakelni.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import tn.wakelni.client.data.model.MenuItem
import tn.wakelni.client.ui.viewmodel.CartReducer
import tn.wakelni.client.ui.viewmodel.CartState

class CartTest {

    private val brik = MenuItem(id = "i1", name = "Brik", price = 4.500, category = "Starters", available = true)
    private val couscous = MenuItem(id = "i2", name = "Couscous", price = 18.255, category = "Mains", available = true)
    private val soldOut = MenuItem(id = "i3", name = "Sold Out", price = 10.000, category = "Mains", available = false)

    @Test
    fun addIncrementDecrementRemove_calculatesSubtotalAccurately() {
        var state = CartState()
        state = CartReducer.addItem(state, "r1", "Djerba Grill", brik)
        state = CartReducer.addItem(state, "r1", "Djerba Grill", couscous)
        state = CartReducer.incrementQuantity(state, "i1")

        // 2 * 4.500 + 18.255 = 27.255
        assertEquals(3, state.totalItemCount)
        assertEquals(27.255, state.subtotal, 0.0001)

        state = CartReducer.decrementQuantity(state, "i2")
        assertEquals(2, state.totalItemCount)
        assertEquals(9.000, state.subtotal, 0.0001)

        state = CartReducer.removeItem(state, "i1")
        assertEquals(0, state.totalItemCount)
        assertNull(state.restaurantId)
    }

    @Test
    fun addItem_ignoresUnavailableMenuItems() {
        val state = CartReducer.addItem(CartState(), "r1", "Djerba Grill", soldOut)
        assertEquals(0, state.items.size)
        assertNull(state.restaurantId)
    }

    @Test
    fun addItem_fromDifferentRestaurant_promptsAndSwitchesOnlyOnConfirm() {
        var state = CartReducer.addItem(CartState(), "r1", "Djerba Grill", brik)
        state = CartReducer.addItem(state, "r2", "Houmt Souk Pizza", couscous)

        assertNotNull(state.pendingSwitch)
        assertEquals("r1", state.restaurantId)
        assertEquals(1, state.items.size)

        // Dismiss keeps original cart
        val dismissed = CartReducer.dismissRestaurantSwitch(state)
        assertNull(dismissed.pendingSwitch)
        assertEquals("r1", dismissed.restaurantId)
        assertEquals("i1", dismissed.items.first().menuItem.id)

        // Confirm replaces cart with new restaurant item
        val confirmed = CartReducer.confirmRestaurantSwitch(state)
        assertNull(confirmed.pendingSwitch)
        assertEquals("r2", confirmed.restaurantId)
        assertEquals("Houmt Souk Pizza", confirmed.restaurantName)
        assertEquals(1, confirmed.items.size)
        assertEquals("i2", confirmed.items.first().menuItem.id)
    }
}

