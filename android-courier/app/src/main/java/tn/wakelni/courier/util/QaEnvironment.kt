package tn.wakelni.courier.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Isolated QA Emulator configuration helper for physical-device testing via `adb reverse`
 * or LAN IP. Defaults to false (live Firebase production) unless explicitly toggled by QA.
 */
object QaEnvironment {
    private const val PREFS = "wakelni_qa_env"
    private const val KEY_EMULATOR = "use_emulator"
    private const val KEY_HOST = "emulator_host"
    private var applied = false

    fun isEmulatorEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_EMULATOR, false)

    fun getEmulatorHost(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HOST, "127.0.0.1")
            ?.trim().orEmpty().ifBlank { "127.0.0.1" }

    fun setEmulatorEnabled(activity: Activity, enabled: Boolean, host: String = "127.0.0.1") {
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_EMULATOR, enabled)
            .putString(KEY_HOST, host.trim().ifBlank { "127.0.0.1" })
            .commit()
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
            ?: Intent(activity, activity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }

    fun applyIfEnabled(context: Context) {
        if (applied || !isEmulatorEnabled(context)) return
        if (FirebaseApp.getApps(context).isEmpty()) return
        val host = getEmulatorHost(context)
        try {
            FirebaseAuth.getInstance().useEmulator(host, 9099)
            FirebaseFirestore.getInstance().useEmulator(host, 8090)
            applied = true
        } catch (_: IllegalStateException) {
            applied = true
        }
    }
}

