package tn.wakelni.courier.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import tn.wakelni.courier.data.model.UserProfile
import tn.wakelni.courier.util.CourierAuthCheckResult
import tn.wakelni.courier.util.CourierAuthErrorReason
import tn.wakelni.courier.util.CourierAuthValidator
import tn.wakelni.courier.util.CourierNotificationHelper

sealed class CourierAuthResult<out T> {
    data class Success<T>(val data: T) : CourierAuthResult<T>()
    data class Error(
        val reason: CourierAuthErrorReason,
        val rawMessage: String? = null,
    ) : CourierAuthResult<Nothing>()
}

/**
 * Handles Firebase Authentication and users/{uid} Firestore courier profile verification.
 *
 * Security guarantees:
 * - No public courier registration exists.
 * - Only Super Admin-provisioned COURIER accounts with suspended == false are authorized.
 * - Non-courier or suspended accounts are immediately signed out.
 */
class CourierAuthRepository(private val context: Context) {

    fun isFirebaseConfigured(): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun restoreSession(): CourierAuthResult<UserProfile?> {
        if (!isFirebaseConfigured()) {
            return CourierAuthResult.Error(CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        val currentUser = auth().currentUser ?: return CourierAuthResult.Success(null)
        val res = fetchAndVerifyCourierProfile(currentUser.uid)
        if (res is CourierAuthResult.Success &&
            CourierNotificationHelper.canRegisterFcmToken(res.data, currentUser.uid)
        ) {
            syncFcmToken(currentUser.uid)
        }
        return res
    }

    suspend fun signIn(email: String, password: String): CourierAuthResult<UserProfile> {
        if (!isFirebaseConfigured()) {
            return CourierAuthResult.Error(CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        return try {
            val credential = auth().signInWithEmailAndPassword(email.trim(), password).await()
            val uid = credential.user?.uid
                ?: return CourierAuthResult.Error(CourierAuthErrorReason.OTHER)
            when (val check = fetchAndVerifyCourierProfile(uid)) {
                is CourierAuthResult.Success -> {
                    val profile = check.data
                    if (profile != null) {
                        syncFcmToken(uid)
                        CourierAuthResult.Success(profile)
                    } else {
                        CourierAuthResult.Error(CourierAuthErrorReason.PROFILE_MISSING)
                    }
                }
                is CourierAuthResult.Error -> check
            }
        } catch (e: Exception) {
            CourierAuthResult.Error(CourierAuthErrorReason.OTHER, e.localizedMessage)
        }
    }

    fun observeCourierProfile(uid: String): Flow<CourierAuthResult<UserProfile>> = callbackFlow {
        if (!isFirebaseConfigured()) {
            trySend(CourierAuthResult.Error(CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED))
            close()
            return@callbackFlow
        }

        val registration = db().collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(CourierAuthResult.Error(CourierAuthErrorReason.OTHER, error.localizedMessage))
                    return@addSnapshotListener
                }
                val profile = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java)?.copy(id = snapshot.id)
                } else {
                    null
                }
                when (val check = CourierAuthValidator.validateCourierProfile(profile)) {
                    is CourierAuthCheckResult.Authorized -> {
                        trySend(CourierAuthResult.Success(check.profile))
                    }
                    is CourierAuthCheckResult.Rejected -> {
                        auth().signOut()
                        trySend(CourierAuthResult.Error(check.reason))
                    }
                }
            }

        awaitClose { registration.remove() }
    }

    /**
     * Updates users/{uid}.isAvailable as permitted by firestore.rules
     * (owner may update fields other than role, restaurantId, suspended).
     */
    suspend fun updateAvailability(uid: String, isAvailable: Boolean): CourierAuthResult<Unit> {
        if (!isFirebaseConfigured()) {
            return CourierAuthResult.Error(CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        val currentUid = auth().currentUser?.uid
        if (currentUid != uid) {
            return CourierAuthResult.Error(CourierAuthErrorReason.ROLE_NOT_COURIER)
        }
        return try {
            db().collection("users").document(uid)
                .update("isAvailable", isAvailable)
                .await()
            CourierAuthResult.Success(Unit)
        } catch (e: Exception) {
            CourierAuthResult.Error(CourierAuthErrorReason.OTHER, e.localizedMessage)
        }
    }

    suspend fun sendPasswordReset(email: String): CourierAuthResult<Unit> {
        if (!isFirebaseConfigured()) {
            return CourierAuthResult.Error(CourierAuthErrorReason.FIREBASE_NOT_CONFIGURED)
        }
        return try {
            auth().sendPasswordResetEmail(email.trim()).await()
            CourierAuthResult.Success(Unit)
        } catch (e: Exception) {
            CourierAuthResult.Error(CourierAuthErrorReason.OTHER, e.localizedMessage)
        }
    }

    suspend fun signOut() {
        if (isFirebaseConfigured()) {
            val uid = auth().currentUser?.uid
            if (!uid.isNullOrBlank()) {
                runCatching {
                    db().collection("users").document(uid)
                        .update("fcmToken", com.google.firebase.firestore.FieldValue.delete())
                        .await()
                }
            }
            auth().signOut()
        }
    }

    private suspend fun fetchAndVerifyCourierProfile(uid: String): CourierAuthResult<UserProfile> {
        return try {
            val snap = db().collection("users").document(uid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java)?.copy(id = snap.id)
            } else {
                null
            }
            when (val check = CourierAuthValidator.validateCourierProfile(profile)) {
                is CourierAuthCheckResult.Authorized -> CourierAuthResult.Success(check.profile)
                is CourierAuthCheckResult.Rejected -> {
                    auth().signOut()
                    CourierAuthResult.Error(check.reason)
                }
            }
        } catch (e: Exception) {
            auth().signOut()
            CourierAuthResult.Error(CourierAuthErrorReason.OTHER, e.localizedMessage)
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

