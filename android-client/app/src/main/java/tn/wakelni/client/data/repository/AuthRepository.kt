package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.model.UserRole

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val reason: AuthErrorReason, val rawMessage: String? = null) : AuthResult<Nothing>()
}

enum class AuthErrorReason {
    FIREBASE_NOT_CONFIGURED,
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_IN_USE,
    NETWORK_ERROR,
    PROFILE_MISSING,
    ROLE_NOT_CLIENT,
    ACCOUNT_SUSPENDED,
    OTHER,
}

object ClientAuthValidator {
    fun validateProfile(profile: UserProfile?): AuthResult<UserProfile> {
        if (profile == null) {
            return AuthResult.Error(AuthErrorReason.PROFILE_MISSING)
        }
        if (profile.role != UserRole.CLIENT.name) {
            return AuthResult.Error(AuthErrorReason.ROLE_NOT_CLIENT)
        }
        if (profile.suspended) {
            return AuthResult.Error(AuthErrorReason.ACCOUNT_SUSPENDED)
        }
        return AuthResult.Success(profile)
    }

    fun classifyAuthException(e: Exception): AuthErrorReason = when (e) {
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException,
        -> AuthErrorReason.INVALID_CREDENTIALS
        is FirebaseAuthUserCollisionException -> AuthErrorReason.EMAIL_ALREADY_IN_USE
        is FirebaseNetworkException -> AuthErrorReason.NETWORK_ERROR
        else -> AuthErrorReason.OTHER
    }
}

/**
 * Wraps Firebase Authentication and users/{uid} Firestore profile checks.
 * Enforces CLIENT-only, non-suspended access on the client mobile app.
 */
class AuthRepository(private val context: Context) {

    fun isFirebaseConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun restoreSession(): AuthResult<UserProfile?> {
        if (!isFirebaseConfigured()) {
            return AuthResult.Error(AuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        val currentUser = auth().currentUser ?: return AuthResult.Success(null)
        val res = fetchAndVerifyClientProfile(currentUser.uid)
        if (res is AuthResult.Success && res.data != null) {
            syncFcmToken(currentUser.uid)
        }
        return res
    }

    suspend fun signIn(email: String, password: String): AuthResult<UserProfile> {
        if (!isFirebaseConfigured()) {
            return AuthResult.Error(AuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        return try {
            val credential = auth().signInWithEmailAndPassword(email.trim(), password).await()
            val uid = credential.user?.uid ?: return AuthResult.Error(AuthErrorReason.OTHER)
            when (val profileRes = fetchAndVerifyClientProfile(uid)) {
                is AuthResult.Success -> {
                    val profile = profileRes.data
                    if (profile != null) {
                        syncFcmToken(uid)
                        AuthResult.Success(profile)
                    } else {
                        AuthResult.Error(AuthErrorReason.PROFILE_MISSING)
                    }
                }
                is AuthResult.Error -> profileRes
            }
        } catch (e: Exception) {
            AuthResult.Error(ClientAuthValidator.classifyAuthException(e), e.localizedMessage)
        }
    }

    /**
     * Registers a new CLIENT user and creates users/{uid} matching firestore.rules:
     * role == 'CLIENT', suspended == false, and no restaurantId field.
     * Rolls back the Auth user if the Firestore write fails.
     */
    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        language: String,
    ): AuthResult<UserProfile> {
        if (!isFirebaseConfigured()) {
            return AuthResult.Error(AuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        return try {
            val credential = auth().createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = credential.user
                ?: return AuthResult.Error(AuthErrorReason.OTHER)

            val docData = hashMapOf(
                "name" to name.trim(),
                "email" to email.trim(),
                "phone" to phone.trim(),
                "role" to UserRole.CLIENT.name,
                "suspended" to false,
                "language" to language,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            try {
                db().collection("users").document(firebaseUser.uid).set(docData).await()
            } catch (firestoreErr: Exception) {
                runCatching { firebaseUser.delete().await() }
                auth().signOut()
                return AuthResult.Error(AuthErrorReason.OTHER, firestoreErr.localizedMessage)
            }

            syncFcmToken(firebaseUser.uid)
            AuthResult.Success(
                UserProfile(
                    id = firebaseUser.uid,
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    role = UserRole.CLIENT.name,
                    suspended = false,
                    language = language,
                ),
            )
        } catch (e: Exception) {
            AuthResult.Error(ClientAuthValidator.classifyAuthException(e), e.localizedMessage)
        }
    }

    suspend fun sendPasswordReset(email: String): AuthResult<Unit> {
        if (!isFirebaseConfigured()) {
            return AuthResult.Error(AuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        return try {
            auth().sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(ClientAuthValidator.classifyAuthException(e), e.localizedMessage)
        }
    }

    suspend fun signOut() {
        if (isFirebaseConfigured()) {
            val uid = auth().currentUser?.uid
            if (!uid.isNullOrBlank()) {
                runCatching {
                    db().collection("users").document(uid)
                        .update("fcmToken", FieldValue.delete())
                        .await()
                }
            }
            auth().signOut()
        }
    }

    private suspend fun fetchAndVerifyClientProfile(uid: String): AuthResult<UserProfile?> {
        return try {
            val snapshot = db().collection("users").document(uid).get().await()
            val profile = if (snapshot.exists()) {
                snapshot.toObject(UserProfile::class.java)?.copy(id = snapshot.id)
            } else {
                null
            }
            when (val validated = ClientAuthValidator.validateProfile(profile)) {
                is AuthResult.Success -> AuthResult.Success(validated.data)
                is AuthResult.Error -> {
                    auth().signOut()
                    validated
                }
            }
        } catch (e: Exception) {
            auth().signOut()
            AuthResult.Error(ClientAuthValidator.classifyAuthException(e), e.localizedMessage)
        }
    }

    private suspend fun syncFcmToken(uid: String) {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                db().collection("users").document(uid).update("fcmToken", token).await()
            }
        }
    }
}
