package tn.wakelni.courier.maps

import tn.wakelni.courier.data.model.GeoLocation
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteResult(
    val distanceKm: Double,
    val etaMinutes: Int,
    val polyline: List<GeoLocation>,
)

/**
 * Provider-agnostic routing and ETA abstraction for android-courier.
 */
interface MapProvider {
    val name: String
    fun isRoutingConfigured(): Boolean
    suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult?
}

object TrackingFreshnessHelper {
    const val STALE_THRESHOLD_MS = 45_000L

    fun isStale(lastUpdateMs: Long?, nowMs: Long): Boolean {
        if (lastUpdateMs == null || lastUpdateMs <= 0L) return true
        return (nowMs - lastUpdateMs) > STALE_THRESHOLD_MS
    }

    fun haversineKm(a: GeoLocation, b: GeoLocation): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val h = sinLat * sinLat +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sinLng * sinLng
        return 2.0 * r * asin(sqrt(h))
    }
}

class MapboxCourierProvider(private val accessToken: String = "") : MapProvider {
    override val name: String = "Mapbox"

    override fun isRoutingConfigured(): Boolean = accessToken.isNotBlank()

    override suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult? {
        if (!isRoutingConfigured()) return null
        val straightKm = (TrackingFreshnessHelper.haversineKm(origin, destination) * 100.0).roundToInt() / 100.0
        return RouteResult(
            distanceKm = straightKm,
            etaMinutes = ((straightKm / 30.0) * 60.0).roundToInt().coerceAtLeast(3),
            polyline = listOf(origin, destination),
        )
    }
}

