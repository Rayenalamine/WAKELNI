package tn.wakelni.courier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.courier.data.model.CourierAvailability
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.data.model.UserRole
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthErrorReason
import tn.wakelni.courier.util.CourierAuthValidator
import tn.wakelni.courier.util.Validation

class CourierAuthValidatorTest {

    @Test
    fun validateCourierProfile_authorizesActiveCourier() {
        val profile = UserProfile(
            id = "courier-1",
            name = "Karim Ben Ali",
            email = "karim@wakelni.tn",
            phone = "+21655123456",
            role = UserRole.COURIER.name,
            suspended = false,
            isAvailable = true,
        )

        val result = CourierAuthValidator.validateCourierProfile(profile)
        assertTrue(result is CourierAuthCheckResult.Authorized)
        assertEquals(profile, (result as CourierAuthCheckResult.Authorized).profile)
    }

    @Test
    fun validateCourierProfile_rejectsMissingProfile() {
        val result = CourierAuthValidator.validateCourierProfile(null)
        assertTrue(result is CourierAuthCheckResult.Rejected)
        assertEquals(
            CourierAuthErrorReason.PROFILE_MISSING,
            (result as CourierAuthCheckResult.Rejected).reason,
        )
    }

    @Test
    fun validateCourierProfile_rejectsNonCourierRoles() {
        val nonCourierRoles = listOf(
            UserRole.CLIENT.name,
            UserRole.RESTAURANT_ADMIN.name,
            UserRole.SUPER_ADMIN.name,
            "",
            "UNKNOWN",
        )
        nonCourierRoles.forEach { role ->
            val profile = UserProfile(
                id = "u-$role",
                role = role,
                suspended = false,
            )
            val result = CourierAuthValidator.validateCourierProfile(profile)
            assertTrue("Expected rejection for role=$role", result is CourierAuthCheckResult.Rejected)
            assertEquals(
                CourierAuthErrorReason.ROLE_NOT_COURIER,
                (result as CourierAuthCheckResult.Rejected).reason,
            )
        }
    }

    @Test
    fun validateCourierProfile_rejectsSuspendedCourier() {
        val suspendedCourier = UserProfile(
            id = "courier-suspended",
            name = "Suspended Courier",
            role = UserRole.COURIER.name,
            suspended = true,
            isAvailable = true,
        )
        val result = CourierAuthValidator.validateCourierProfile(suspendedCourier)
        assertTrue(result is CourierAuthCheckResult.Rejected)
        assertEquals(
            CourierAuthErrorReason.ACCOUNT_SUSPENDED,
            (result as CourierAuthCheckResult.Rejected).reason,
        )
    }

    @Test
    fun mapAvailability_mapsNullableBooleanAccurately() {
        assertEquals(CourierAvailability.ONLINE, CourierAuthValidator.mapAvailability(true))
        assertEquals(CourierAvailability.OFFLINE, CourierAuthValidator.mapAvailability(false))
        assertEquals(CourierAvailability.OFFLINE, CourierAuthValidator.mapAvailability(null))
    }

    @Test
    fun canToggleAvailability_onlyAllowsActiveNonSuspendedCourier() {
        assertTrue(
            CourierAuthValidator.canToggleAvailability(
                UserProfile(id = "c1", role = UserRole.COURIER.name, suspended = false),
            ),
        )
        assertFalse(
            CourierAuthValidator.canToggleAvailability(
                UserProfile(id = "c2", role = UserRole.COURIER.name, suspended = true),
            ),
        )
        assertFalse(
            CourierAuthValidator.canToggleAvailability(
                UserProfile(id = "u1", role = UserRole.CLIENT.name, suspended = false),
            ),
        )
        assertFalse(CourierAuthValidator.canToggleAvailability(null))
    }

    @Test
    fun validationHelpers_validateEmailAndPassword() {
        assertTrue(Validation.isValidEmail("courier@wakelni.tn"))
        assertFalse(Validation.isValidEmail("not-an-email"))
        assertTrue(Validation.isValidPassword("123456"))
        assertFalse(Validation.isValidPassword("12345"))
    }
}

