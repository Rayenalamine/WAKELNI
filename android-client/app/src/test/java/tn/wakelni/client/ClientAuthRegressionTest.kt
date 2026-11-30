package tn.wakelni.client

import com.google.firebase.FirebaseNetworkException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.model.UserRole
import tn.wakelni.client.data.repository.AuthErrorReason
import tn.wakelni.client.data.repository.AuthResult
import tn.wakelni.client.data.repository.ClientAuthValidator

class ClientAuthRegressionTest {

    @Test
    fun validateProfile_acceptsActiveClientAndRejectsOtherRolesOrSuspended() {
        val activeClient = UserProfile(
            id = "client-1",
            name = "Amina",
            email = "amina@wakelni.tn",
            role = UserRole.CLIENT.name,
            suspended = false,
        )
        val ok = ClientAuthValidator.validateProfile(activeClient)
        assertTrue(ok is AuthResult.Success)

        val missing = ClientAuthValidator.validateProfile(null)
        assertEquals(AuthResult.Error(AuthErrorReason.PROFILE_MISSING), missing)

        val courier = ClientAuthValidator.validateProfile(activeClient.copy(role = UserRole.COURIER.name))
        assertEquals(AuthResult.Error(AuthErrorReason.ROLE_NOT_CLIENT), courier)

        val suspended = ClientAuthValidator.validateProfile(activeClient.copy(suspended = true))
        assertEquals(AuthResult.Error(AuthErrorReason.ACCOUNT_SUSPENDED), suspended)
    }

    @Test
    fun classifyAuthException_mapsGenericExceptionsSafely() {
        assertEquals(
            AuthErrorReason.OTHER,
            ClientAuthValidator.classifyAuthException(IllegalStateException("other")),
        )
    }
}

