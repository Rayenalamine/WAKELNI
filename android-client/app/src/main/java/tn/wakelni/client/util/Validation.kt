package tn.wakelni.client.util

import java.util.Locale

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * Pure validation and formatting helpers used across UI and unit tests.
 */
object Validation {
    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun isNonBlank(value: String): Boolean = value.trim().isNotEmpty()

    fun isValidLatitude(lat: Double): Boolean = lat.isFinite() && lat in -90.0..90.0

    fun isValidLongitude(lng: Double): Boolean = lng.isFinite() && lng in -180.0..180.0

    fun isValidAddressFields(label: String, street: String, city: String): Boolean =
        isNonBlank(label) && isNonBlank(street) && isNonBlank(city)

    fun formatPriceTnd(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        return String.format(Locale.US, "%.3f TND", safe)
    }
}
