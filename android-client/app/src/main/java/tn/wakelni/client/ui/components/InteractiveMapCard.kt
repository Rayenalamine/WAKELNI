package tn.wakelni.client.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.ui.theme.WakelniSpacing

data class MapMarker(
    val id: String,
    val label: String,
    val location: GeoLocation,
    val colorHex: String,
)

/**
 * Real interactive MapLibre GL JS map rendered inside an Android WebView using OpenFreeMap tiles
 * (with OpenStreetMap/OpenFreeMap attribution). Supports restaurant/customer/courier markers,
 * route polylines, and interactive tap-to-pin selection.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InteractiveMapCard(
    center: GeoLocation,
    markers: List<MapMarker>,
    polyline: List<GeoLocation> = emptyList(),
    interactiveSelection: Boolean = false,
    onLocationPicked: ((GeoLocation) -> Unit)? = null,
    height: Dp = 220.dp,
    statusBanner: String? = null,
    modifier: Modifier = Modifier,
) {
    val payloadJson = remember(center, markers, polyline, interactiveSelection) {
        JSONObject().apply {
            put("center", JSONArray().put(center.lng).put(center.lat))
            put("interactiveSelection", interactiveSelection)
            put(
                "markers",
                JSONArray().apply {
                    markers.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("label", m.label)
                                put("lng", m.location.lng)
                                put("lat", m.location.lat)
                                put("color", m.colorHex)
                            },
                        )
                    }
                },
            )
            put(
                "polyline",
                JSONArray().apply {
                    polyline.forEach { pt ->
                        put(JSONArray().put(pt.lng).put(pt.lat))
                    }
                },
            )
        }.toString()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(WakelniSpacing.sm)) {
            if (!statusBanner.isNullOrBlank()) {
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = WakelniSpacing.xs, vertical = WakelniSpacing.xs),
                )
                Spacer(modifier = Modifier.height(WakelniSpacing.xs))
            }
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(RoundedCornerShape(12.dp)),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onMapTap(lat: Double, lng: Double) {
                                    onLocationPicked?.let { cb ->
                                        post { cb(GeoLocation(lat = lat, lng = lng)) }
                                    }
                                }
                            },
                            "WakelniBridge",
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                val escaped = JSONObject.quote(payloadJson)
                                view?.evaluateJavascript("window.updateWakelniMap($escaped);", null)
                            }
                        }
                        loadDataWithBaseURL(
                            "https://wakelni-c6fbd.web.app/",
                            MAPLIBRE_HTML,
                            "text/html",
                            "UTF-8",
                            null,
                        )
                    }
                },
                update = { webView ->
                    val escaped = JSONObject.quote(payloadJson)
                    webView.evaluateJavascript("if (window.updateWakelniMap) window.updateWakelniMap($escaped);", null)
                },
            )
        }
    }
}

private const val MAPLIBRE_HTML = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
<link href="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.css" rel="stylesheet"/>
<script src="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.js"></script>
<style>
  html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #EFECE6; }
  .wakelni-pin { width: 18px; height: 18px; border-radius: 50%; border: 2px solid #fff; box-shadow: 0 2px 6px rgba(0,0,0,0.35); }
</style>
</head>
<body>
<div id="map"></div>
<script>
  const map = new maplibregl.Map({
    container: 'map',
    style: 'https://tiles.openfreemap.org/styles/liberty',
    center: [10.8451, 33.8076],
    zoom: 12.2,
    attributionControl: true
  });
  let mapReady = false;
  let pendingPayload = null;
  let activeMarkers = [];
  let interactive = false;

  map.on('load', () => {
    mapReady = true;
    map.addSource('route', {
      type: 'geojson',
      data: { type: 'Feature', geometry: { type: 'LineString', coordinates: [] } }
    });
    map.addLayer({
      id: 'route-line',
      type: 'line',
      source: 'route',
      paint: { 'line-color': '#CF4318', 'line-width': 4, 'line-opacity': 0.85 }
    });
    if (pendingPayload) applyPayload(pendingPayload);
  });

  map.on('click', (e) => {
    if (interactive && window.WakelniBridge) {
      window.WakelniBridge.onMapTap(e.lngLat.lat, e.lngLat.lng);
    }
  });

  function applyPayload(payloadStr) {
    const data = JSON.parse(payloadStr);
    interactive = Boolean(data.interactiveSelection);
    activeMarkers.forEach(m => m.remove());
    activeMarkers = [];
    const bounds = new maplibregl.LngLatBounds();
    let count = 0;
    (data.markers || []).forEach(m => {
      const el = document.createElement('div');
      el.className = 'wakelni-pin';
      el.style.background = m.color || '#CF4318';
      const marker = new maplibregl.Marker({ element: el })
        .setLngLat([m.lng, m.lat])
        .setPopup(new maplibregl.Popup({ offset: 16 }).setText(m.label || ''))
        .addTo(map);
      activeMarkers.push(marker);
      bounds.extend([m.lng, m.lat]);
      count++;
    });
    const src = map.getSource('route');
    if (src) {
      src.setData({
        type: 'Feature',
        geometry: { type: 'LineString', coordinates: data.polyline || [] }
      });
    }
    if (count > 1) {
      map.fitBounds(bounds, { padding: 42, maxZoom: 14.5, duration: 300 });
    } else if (data.center) {
      map.setCenter(data.center);
    }
  }

  window.updateWakelniMap = function(payloadStr) {
    if (!mapReady) { pendingPayload = payloadStr; return; }
    applyPayload(payloadStr);
  };
</script>
</body>
</html>
"""

