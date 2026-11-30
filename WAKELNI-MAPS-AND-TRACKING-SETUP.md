# WAKELNI — MAPS & TRACKING SETUP GUIDE

## 1. Architecture
- **Vector Map Rendering:** `maplibre-gl` (Web) with OpenFreeMap (`https://tiles.openfreemap.org/styles/liberty`, OSM attribution included).
- **Geocoding & Routing Abstraction:** `MapProvider` (`web/src/services/mapProvider.ts`, `android-client/.../maps/MapProvider.kt`, `android-courier/.../maps/MapProvider.kt`) with `MapboxMapProvider`.
- **Service Area Validation:** `ServiceAreaValidator` & `isLocationInServiceArea` validate Djerba delivery zones (`Houmt Souk`, `Midoun & Tourist Zone`, `Aghir & Ajim`).

## 2. API Key Configuration (Keep Outside Git)
When enabling commercial Mapbox Geocoding & Directions:
1. Obtain a restricted Mapbox public token (`pk.*`) restricted to:
   - Web domain: `https://wakelni-c6fbd.web.app/*`
   - Android packages: `tn.wakelni.client`, `tn.wakelni.courier`
   - Scopes: `styles:read`, `fonts:read`, `geocoding:read`, `directions:read`
2. Add to `web/.env.local` (git-ignored): `VITE_MAPBOX_ACCESS_TOKEN=pk.your_token`
3. Add to `android-client/local.properties` and `android-courier/local.properties` (git-ignored): `MAPBOX_ACCESS_TOKEN=pk.your_token`

Without a token, routing/geocoding APIs report `isRoutingConfigured() == false` and never fabricate routes or ETAs.

## 3. Djerba Field Test Plan
1. Place a test restaurant and customer delivery address in Houmt Souk / Midoun.
2. Have a courier physically in Djerba sign into `android-courier`, go Online, claim the `READY` order, and start `CourierLocationService` (`fused` provider, `mock_location == 0`).
3. Drive from the restaurant to the customer address, verifying live marker updates in `orderTracking/{orderId}`, ETA updates, GPS loss/recovery handling, and automatic tracking shutdown on `DELIVERED`.

