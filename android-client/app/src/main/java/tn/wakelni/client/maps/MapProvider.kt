package tn.wakelni.client.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import tn.wakelni.client.data.model.GeoLocation
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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

object TrackingFreshnessHelper {
    const val STALE_THRESHOLD_MS = 45_000L

    fun isStale(lastUpdateMs: Long?, nowMs: Long): Boolean {
        if (lastUpdateMs == null || lastUpdateMs <= 0L) return true
        return (nowMs - lastUpdateMs) > STALE_THRESHOLD_MS
    }

    fun ageSeconds(lastUpdateMs: Long?, nowMs: Long): Long? {
        if (lastUpdateMs == null || lastUpdateMs <= 0L) return null
        return ((nowMs - lastUpdateMs).coerceAtLeast(0L)) / 1000L
    }
}

class MapboxMapProvider(private val accessToken: String = "") : MapProvider {
    override val name: String = "Mapbox"

    override fun isRoutingConfigured(): Boolean = accessToken.isNotBlank()

    override suspend fun geocode(query: String): List<GeocodeResult> {
        if (!isRoutingConfigured() || query.isBlank()) return emptyList()
        return withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val tokenEncoded = URLEncoder.encode(accessToken.trim(), "UTF-8")
                val url = "https://api.mapbox.com/geocoding/v5/mapbox.places/$encoded.json" +
                    "?country=tn&proximity=10.8451,33.8076&limit=5&access_token=$tokenEncoded"
                val body = httpGet(url) ?: return@runCatching emptyList()
                val features = JSONObject(body).optJSONArray("features") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until features.length()) {
                        val f = features.getJSONObject(i)
                        val center = f.optJSONArray("center") ?: continue
                        if (center.length() < 2) continue
                        add(
                            GeocodeResult(
                                label = f.optString("place_name"),
                                location = GeoLocation(lat = center.getDouble(1), lng = center.getDouble(0)),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    override suspend fun reverseGeocode(location: GeoLocation): String? {
        if (!isRoutingConfigured()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val tokenEncoded = URLEncoder.encode(accessToken.trim(), "UTF-8")
                val url = "https://api.mapbox.com/geocoding/v5/mapbox.places/" +
                    "${location.lng},${location.lat}.json?limit=1&access_token=$tokenEncoded"
                val body = httpGet(url) ?: return@runCatching null
                val features = JSONObject(body).optJSONArray("features") ?: return@runCatching null
                if (features.length() == 0) null else features.getJSONObject(0).optString("place_name").ifBlank { null }
            }.getOrNull()
        }
    }

    override suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult? {
        if (!isRoutingConfigured()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val tokenEncoded = URLEncoder.encode(accessToken.trim(), "UTF-8")
                val coords = "${origin.lng},${origin.lat};${destination.lng},${destination.lat}"
                val url = "https://api.mapbox.com/directions/v5/mapbox/driving/$coords" +
                    "?geometries=geojson&overview=full&access_token=$tokenEncoded"
                val body = httpGet(url) ?: return@runCatching null
                val routes = JSONObject(body).optJSONArray("routes") ?: return@runCatching null
                if (routes.length() == 0) return@runCatching null
                val route = routes.getJSONObject(0)
                val distKm = ((route.optDouble("distance", 0.0) / 1000.0) * 100.0).roundToInt() / 100.0
                val etaMins = (route.optDouble("duration", 0.0) / 60.0).roundToInt().coerceAtLeast(1)
                val coordsArray = route.optJSONObject("geometry")?.optJSONArray("coordinates")
                val polyline = buildList {
                    if (coordsArray != null) {
                        for (i in 0 until coordsArray.length()) {
                            val pt = coordsArray.getJSONArray(i)
                            if (pt.length() >= 2) {
                                add(GeoLocation(lat = pt.getDouble(1), lng = pt.getDouble(0)))
                            }
                        }
                    }
                }
                RouteResult(
                    distanceKm = distKm,
                    etaMinutes = etaMins,
                    polyline = if (polyline.isEmpty()) listOf(origin, destination) else polyline,
                )
            }.getOrNull()
        }
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}

/**
 * Free OpenStreetMap / OSRM road-following routing provider used when no commercial Mapbox key is configured.
 * Returns null if unreachable (never invents road routes or ETAs).
 */
class OsrmMapProvider(
    private val baseUrl: String = "https://router.project-osrm.org",
) : MapProvider {
    override val name: String = "OSRM"

    override fun isRoutingConfigured(): Boolean = true

    override suspend fun geocode(query: String): List<GeocodeResult> = emptyList()

    override suspend fun reverseGeocode(location: GeoLocation): String? = null

    override suspend fun computeRoute(origin: GeoLocation, destination: GeoLocation): RouteResult? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val coords = "${origin.lng},${origin.lat};${destination.lng},${destination.lat}"
                val url = "${baseUrl.trimEnd('/')}/route/v1/driving/$coords?overview=full&geometries=geojson"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                val body = try {
                    if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
                } finally {
                    conn.disconnect()
                } ?: return@runCatching null

                val routes = JSONObject(body).optJSONArray("routes") ?: return@runCatching null
                if (routes.length() == 0) return@runCatching null
                val route = routes.getJSONObject(0)
                val distKm = ((route.optDouble("distance", 0.0) / 1000.0) * 100.0).roundToInt() / 100.0
                val etaMins = (route.optDouble("duration", 0.0) / 60.0).roundToInt().coerceAtLeast(1)
                val coordsArray = route.optJSONObject("geometry")?.optJSONArray("coordinates")
                val polyline = buildList {
                    if (coordsArray != null) {
                        for (i in 0 until coordsArray.length()) {
                            val pt = coordsArray.getJSONArray(i)
                            if (pt.length() >= 2) add(GeoLocation(lat = pt.getDouble(1), lng = pt.getDouble(0)))
                        }
                    }
                }
                if (polyline.isEmpty()) null else RouteResult(distKm, etaMins, polyline)
            }.getOrNull()
        }
    }
}
