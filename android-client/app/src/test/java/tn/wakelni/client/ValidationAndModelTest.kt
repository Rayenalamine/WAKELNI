package tn.wakelni.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.client.data.model.Order
import tn.wakelni.client.data.model.OrderStatus
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.model.UserRole
import tn.wakelni.client.util.Validation

class ValidationAndModelTest {

    @Test
    fun emailValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(Validation.isValidEmail("client@wakelni.tn"))
        assertFalse(Validation.isValidEmail(""))
        assertFalse(Validation.isValidEmail("not-an-email"))
        assertFalse(Validation.isValidEmail("user@domain"))
    }

    @Test
    fun passwordValidation_requiresAtLeastSixCharacters() {
        assertTrue(Validation.isValidPassword("123456"))
        assertFalse(Validation.isValidPassword("12345"))
        assertFalse(Validation.isValidPassword(""))
    }

    @Test
    fun formatPriceTnd_formatsThreeDecimals() {
        assertEquals("12.500 TND", Validation.formatPriceTnd(12.5))
        assertEquals("0.000 TND", Validation.formatPriceTnd(0.0))
        assertEquals("0.000 TND", Validation.formatPriceTnd(Double.NaN))
    }

    @Test
    fun models_matchExpectedDefaultsAndEnums() {
        val profile = UserProfile(name = "Ali", email = "ali@wakelni.tn", role = UserRole.CLIENT.name)
        assertEquals("CLIENT", profile.role)
        assertFalse(profile.suspended)
        assertEquals(null, profile.restaurantId)

        val order = Order()
        assertEquals("CASH", order.paymentMethod)
        assertEquals(OrderStatus.PLACED.name, order.status)
        assertEquals(null, order.courierId)
    }
}

