package tn.wakelni.courier.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import tn.wakelni.courier.data.model.GeoLocation
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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

    fun ageSeconds(lastUpdateMs: Long?, nowMs: Long): Long? {
        if (lastUpdateMs == null || lastUpdateMs <= 0L) return null
        return ((nowMs - lastUpdateMs).coerceAtLeast(0L)) / 1000L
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
        return withContext(Dispatchers.IO) {
            runCatching {
                val tokenEncoded = URLEncoder.encode(accessToken.trim(), "UTF-8")
                val coords = "${origin.lng},${origin.lat};${destination.lng},${destination.lat}"
                val url = "https://api.mapbox.com/directions/v5/mapbox/driving/$coords" +
                    "?geometries=geojson&overview=full&access_token=$tokenEncoded"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                val body = try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.bufferedReader().use { it.readText() }
                    } else {
                        null
                    }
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
}

/**
 * Free OpenStreetMap / OSRM road-following routing provider used when no commercial Mapbox key is configured.
 * Returns null if unreachable (never invents road routes or ETAs).
 */
class OsrmCourierProvider(
    private val baseUrl: String = "https://router.project-osrm.org",
) : MapProvider {
    override val name: String = "OSRM"

    override fun isRoutingConfigured(): Boolean = true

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
