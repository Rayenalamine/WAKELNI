package tn.wakelni.courier.util

import java.util.Locale

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * Pure input validation and formatting helpers for the courier app.
 */
object Validation {
    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun formatPriceTnd(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        return String.format(Locale.US, "%.3f TND", safe)
    }

    fun formatDistanceKm(distanceKm: Double): String {
        val safe = if (distanceKm.isFinite() && distanceKm >= 0.0) distanceKm else 0.0
        return String.format(Locale.US, "%.1f km", safe)
    }
}
