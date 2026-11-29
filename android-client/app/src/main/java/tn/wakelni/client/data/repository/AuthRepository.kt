package tn.wakelni.client.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.wakelni.client.data.model.UserProfile
import tn.wakelni.client.data.model.UserRole

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val reason: AuthErrorReason, val rawMessage: String? = null) : AuthResult<Nothing>()
}

enum class AuthErrorReason {
    FIREBASE_NOT_CONFIGURED,
    PROFILE_MISSING,
    ROLE_NOT_CLIENT,
    OTHER,
}

/**
 * Wraps Firebase Authentication and users/{uid} Firestore profile checks.
 * Enforces CLIENT-only access on the client mobile app.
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
        return fetchAndVerifyClientProfile(currentUser.uid)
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
                    if (profile != null) AuthResult.Success(profile)
                    else AuthResult.Error(AuthErrorReason.PROFILE_MISSING)
                }
                is AuthResult.Error -> profileRes
            }
        } catch (e: Exception) {
            AuthResult.Error(AuthErrorReason.OTHER, e.localizedMessage)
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
                return AuthResult.Error(AuthErrorReason.OTHER, firestoreErr.localizedMessage)
            }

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
            AuthResult.Error(AuthErrorReason.OTHER, e.localizedMessage)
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
            AuthResult.Error(AuthErrorReason.OTHER, e.localizedMessage)
        }
    }

    fun signOut() {
        if (isFirebaseConfigured()) {
            auth().signOut()
        }
    }

    private suspend fun fetchAndVerifyClientProfile(uid: String): AuthResult<UserProfile?> {
        return try {
            val snapshot = db().collection("users").document(uid).get().await()
            if (!snapshot.exists()) {
                auth().signOut()
                return AuthResult.Error(AuthErrorReason.PROFILE_MISSING)
            }
            val profile = snapshot.toObject(UserProfile::class.java)?.copy(id = snapshot.id)
            if (profile == null) {
                auth().signOut()
                return AuthResult.Error(AuthErrorReason.PROFILE_MISSING)
            }
            if (profile.role != UserRole.CLIENT.name) {
                auth().signOut()
                return AuthResult.Error(AuthErrorReason.ROLE_NOT_CLIENT)
            }
            AuthResult.Success(profile)
        } catch (e: Exception) {
            auth().signOut()
            AuthResult.Error(AuthErrorReason.OTHER, e.localizedMessage)
        }
    }
}

