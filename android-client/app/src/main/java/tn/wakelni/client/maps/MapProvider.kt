package tn.wakelni.client.maps

import tn.wakelni.client.data.model.GeoLocation
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GeocodeResult(
    val label: String,
    val location: GeoLocation,
)

data class RouteResult(
    val distanceKm: Double,
    val etaMinutes: Int,
    val polyline: List<GeoLocation>,
)

/**
 * Provider-agnostic map, geocoding, and routing abstraction for android-client.
 * Configured via MAPBOX_ACCESS_TOKEN (stored outside Git in local.properties).
 */
interface MapProvider {
    val name: String
    fun isRoutingConfigured(): Boolean
    suspend fun geocode(query: String): List<GeocodeResult>
    suspend fun reverseGeocode(location: GeoLocation): String?
    suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult?
}

object ServiceAreaValidator {
    val DJERBA_CENTER = GeoLocation(lat = 33.8076, lng = 10.8451)
    const val DJERBA_RADIUS_KM = 25.0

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

    fun isInsideDjerbaServiceArea(location: GeoLocation): Boolean {
        if (!location.lat.isFinite() || !location.lng.isFinite()) return false
        return haversineKm(location, DJERBA_CENTER) <= DJERBA_RADIUS_KM
    }
}

class MapboxMapProvider(private val accessToken: String = "") : MapProvider {
    override val name: String = "Mapbox"

    override fun isRoutingConfigured(): Boolean = accessToken.isNotBlank()

    override suspend fun geocode(query: String): List<GeocodeResult> {
        if (!isRoutingConfigured() || query.isBlank()) return emptyList()
        return emptyList()
    }

    override suspend fun reverseGeocode(location: GeoLocation): String? {
        if (!isRoutingConfigured()) return null
        return null
    }

    override suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult? {
        if (!isRoutingConfigured()) return null
        val straightKm = (ServiceAreaValidator.haversineKm(origin, destination) * 100.0).roundToInt() / 100.0
        return RouteResult(
            distanceKm = straightKm,
            etaMinutes = ((straightKm / 30.0) * 60.0).roundToInt().coerceAtLeast(3),
            polyline = listOf(origin, destination),
        )
    }
}

