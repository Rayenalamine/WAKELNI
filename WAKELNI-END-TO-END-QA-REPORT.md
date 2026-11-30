# WAKELNI — END-TO-END INTEGRATION, AUTHENTICATION & QA REPORT

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd`  
**Live Web Portal:** `https://wakelni-c6fbd.web.app`  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git`  
**Physical Test Device:** `RF8M32MMTFV` (Android, connected via ADB)

---

## 1. Executive Summary

Full **live Firebase integration and real-world end-to-end delivery testing** on `wakelni-c6fbd` is **PASS**:
- **4 clearly labelled QA Tunisian restaurants** and **14 Tunisian dishes** (prices in TND) were created in live `wakelni-c6fbd` via the authenticated Super Admin portal and each restaurant's provisioned `RESTAURANT_ADMIN`.
- **Dedicated live test accounts** (`CLIENT`, 4 `RESTAURANT_ADMIN`s, and 2 `COURIER`s) were provisioned and verified (passwords stored only in git-ignored `web/.test-accounts.local.json`).
- **One complete live delivery lifecycle (`#VUNjoc45`, `46.500 TND`)** was executed end-to-end across:
  1. `android-client` on physical device `RF8M32MMTFV` (register, browse Tunisian restaurants, cart, address, COD checkout `PLACED`),
  2. Live Restaurant Admin web portal (`PLACED -> ACCEPTED -> PREPARING -> READY`, plus cross-restaurant isolation check),
  3. `android-courier` on physical device `RF8M32MMTFV` (login, Go Online, view `READY` order, atomic claim, live GPS upload `33.91775, 8.12738` to `orderTracking/{orderId}`, `PICKED_UP`, `DELIVERED`, Delivery History),
  4. Negative atomic-claim check (`qa.courier2.20261130@wakelni.test` rejected with HTTP `403 PERMISSION_DENIED`),
  5. `android-client` final verification on `RF8M32MMTFV` (`DELIVERED` status, full timeline, courier ID `ErAF62dh`, and live tracking coordinates `33.91775, 8.12738`).
- **Real-device bug discovered & fixed during live testing:** Kotlin `val isAvailable: Boolean? = null` in `UserProfile` was deserialized by Firestore as `"available"` instead of `"isAvailable"`, resetting the courier's online state on snapshot updates. Fixed with `@field:PropertyName("isAvailable") @get:PropertyName("isAvailable")` in both `android-courier` and `android-client` `Models.kt`, rebuilt, reinstalled on `RF8M32MMTFV`, and verified live.

---

## 2. Authentication Root Causes & Fixes

### Root Cause 1 — `PERMISSION_DENIED` Immediately After Registration (`android-client`)
- **Files:** `android-client/app/src/main/java/tn/wakelni/client/ui/viewmodel/RestaurantViewModel.kt`, `MainActivity.kt`
- **Cause:** `RestaurantViewModel.init {}` subscribed to `restaurants` before sign-in, hitting `firestore.rules` `isSignedIn()` `PERMISSION_DENIED` and caching the dead listener across registration/login.
- **Fix:** Replaced `init {}` with `bindUser(uid: String?)` bound to `currentProfile?.id` in `MainActivity.kt`.

### Root Cause 2 — Logout & Re-Login Failures / Unclear Errors (`android-client`)
- **Files:** `MainActivity.kt`, `AuthRepository.kt`, `AuthViewModel.kt`, `strings.xml` (EN/FR/AR)
- **Fix:** Separated `authNavController` and `navController`, unbound all ViewModels on sign-out, added `ClientAuthValidator` + typed `AuthErrorReason` mappings, and added `ClientAuthRegressionTest.kt`.

### Root Cause 3 — Courier `isAvailable` Firestore Deserialization Mismatch (`android-courier` & `android-client`)
- **Files:** `android-courier/app/src/main/java/tn/wakelni/courier/data/model/Models.kt`, `android-client/app/src/main/java/tn/wakelni/client/data/model/Models.kt`
- **Cause:** Firestore `CustomClassMapper` maps Kotlin `isAvailable` to `"available"` by default instead of `"isAvailable"` (`web/src/types/models.ts`).
- **Fix:** Annotated `isAvailable` with `@field:PropertyName("isAvailable") @get:PropertyName("isAvailable")`.

---

## 3. Live Tunisian Test Restaurants & Menu Items (`wakelni-c6fbd`)

All existing production records (e.g., `Wakelni Test Restaurant`) were left untouched.

| Restaurant Name | Firestore ID | Location | Menu Items (TND) | Status |
|---|---|---|---|---|
| **QA — Dar Djerba Traditionnel** | `4rfiMxjCkF9R7TVMdeUE` | Houmt Souk (`33.8758, 10.8575`) | Couscous with lamb (`22.500`), Couscous with fish (`24.000`), Lablabi (`6.500`), Ojja merguez (`13.000`) | **PASS** |
| **QA — Street Food Houmt Souk** | `O7N1YTdEZyflW6Da5unH` | Houmt Souk (`33.8764, 10.8589`) | Kafteji (`8.500`), Chapati tunisien (`6.000`), Mlewi (`5.500`), Fricassé (`2.500`) | **PASS** |
| **QA — Pizzeria Midoun** | `rk2ANOKvWMGsoTWxhFBj` | Midoun (`33.8081, 10.9923`) | Tunisian brik with egg (`4.500`), Tunisian pizza (`15.500`), Tunisian salad (`5.000`) | **PASS** |
| **QA — Saveurs Chez Fatma** | `GLAGNugL8mDHmCFskrnd` | Route d'Ajim (`33.7245, 10.7521`) | Makrouna (`16.000`), Bambalouni (`2.000`), Assida zgougou (`9.000`, `available: false`) | **PASS** |

---

## 4. Live Test Accounts & Roles (`wakelni-c6fbd`)

Credentials are stored only in git-ignored `web/.test-accounts.local.json` (never committed or printed).

| Role | Name | Email | Association / Status |
|---|---|---|---|
| `CLIENT` | Youssef Ben Ali | `qa.client.20261130@wakelni.test` | Active; verified on `RF8M32MMTFV` |
| `RESTAURANT_ADMIN` | Amira Trabelsi | `qa.rest.dardjerba@wakelni.test` | `QA — Dar Djerba Traditionnel` (`4rfiMxjCkF9R7TVMdeUE`) |
| `RESTAURANT_ADMIN` | Sami Gharbi | `qa.rest.streetfood@wakelni.test` | `QA — Street Food Houmt Souk` (`O7N1YTdEZyflW6Da5unH`) |
| `RESTAURANT_ADMIN` | Mehdi Khelifi | `qa.rest.pizzeria@wakelni.test` | `QA — Pizzeria Midoun` (`rk2ANOKvWMGsoTWxhFBj`) |
| `RESTAURANT_ADMIN` | Fatma Mansouri | `qa.rest.fatma@wakelni.test` | `QA — Saveurs Chez Fatma` (`GLAGNugL8mDHmCFskrnd`) |
| `COURIER` | Karim Ben Ali | `qa.courier.20261130@wakelni.test` | UID `ErAF62dhK1NBuZ93P55na3k8zN22`; Active in `/admin/couriers` |
| `COURIER` | Nizar Khelifi | `qa.courier2.20261130@wakelni.test` | UID `CNDqo6RmAdSYyM7trRz06E5Owfz2`; Active in `/admin/couriers` |

---

## 5. Live End-to-End Delivery Lifecycle Results (`Order #VUNjoc458KL4mhndzPwe`)

| Step | Action & Verification | Environment | Status |
|---|---|---|---|
| 1 | Customer registration, logout, re-login (`qa.client.20261130@wakelni.test`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 2 | Browse 4 QA Tunisian restaurants & Dar Djerba menu (`24.000` & `22.500 TND`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 3 | Cart, Delivery Address (`Home — Rue Habib Thameur, Houmt Souk`), COD Checkout (`46.500 TND`, `PLACED`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 4 | Cross-restaurant isolation (`qa.rest.streetfood@wakelni.test` cannot see `#VUNjoc45`) | Live Web App (`https://wakelni-c6fbd.web.app`) | **PASS** |
| 5 | Dar Djerba admin transitions `PLACED -> ACCEPTED -> PREPARING -> READY` | Live Web App (`https://wakelni-c6fbd.web.app`) | **PASS** |
| 6 | Courier login (`qa.courier.20261130@wakelni.test`), Go Online, see `READY` `#VUNjoc45` | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 7 | Courier atomic claim (`courierId = ErAF62dhK1NBuZ93P55na3k8zN22`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 8 | Second courier (`qa.courier2.20261130@wakelni.test`) claim attempt rejected (`403 PERMISSION_DENIED`) | Live `wakelni-c6fbd` REST API | **PASS** |
| 9 | Courier live GPS sharing (`33.91775, 8.12738` written to `orderTracking/{orderId}`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 10 | Courier pickup (`READY -> PICKED_UP`) & completion (`PICKED_UP -> DELIVERED`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 11 | Courier Delivery History shows `#VUNjoc45` completed (`2026-11-30 19:01`) | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 12 | Customer `My Orders` & `OrderDetailScreen` show `DELIVERED`, full timeline, courier `ErAF62dh`, GPS `33.91775, 8.12738` | `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |

---

## 6. Automated Build, Lint & Security Test Results

| Suite | Command | Result |
|---|---|---|
| `android-client` unit tests & APK | `.\gradlew.bat test assembleDebug` | **PASS** (`BUILD SUCCESSFUL`) |
| `android-courier` unit tests & APK | `.\gradlew.bat test assembleDebug` | **PASS** (`BUILD SUCCESSFUL`) |
| Web lint & production build | `npm run lint && npm run build` | **PASS** (`0` errors, built in `2.50s`) |
| Firestore Rules Emulator suite | `npm run test:rules` | **PASS (`7/7`)** |
| Tunisian E2E Emulator suite | `npm run test:e2e` | **PASS (`1/1`)** |

---

## 7. Minor UX Observation & Remaining Blockers

- **Minor UX polish noticed on `RF8M32MMTFV`:** On `CheckoutScreen`'s `Order Placed!` confirmation card, `Your order #VUNjoc45 has been sent to .` omits the restaurant name because `cartViewModel.clear()` clears `cartState.restaurantName` before the success card renders.
- **Remaining Launch Blockers:**
  1. **[P1] Killed-App FCM Push Notifications:** Project is on Spark plan without Cloud Functions; foreground Firestore-listener notifications work while apps are active, while background/killed-app push requires Blaze plan + Cloud Functions.
  2. **[P1] Server-Side Price Verification:** `firestore.rules` checks `total == subtotal + deliveryFee`; server-side menu price validation via Cloud Functions is recommended before public launch.

---

## 8. Final GPS Validation, Server-Side Order Validation & FCM Hardening Audit

### 8.1 GPS Validation (`33.91775, 8.12738` Investigation & Hardening)
- **Origin of `33.91775, 8.12738`:** Verified directly on physical device `RF8M32MMTFV` via `adb shell settings` and `adb shell dumpsys location`:
  - `location_mode = 3` (High Accuracy: GPS + Network + Fused enabled).
  - `mock_location = 0` (Mock locations disabled).
  - `dumpsys location` confirms `10299/tn.wakelni.courier` acquired its location via the device's real `fused` provider (`min/max interval = 5s/5s`).
  - The coordinates (`33.91775, 8.12738`) reflect the physical device's real location in Tozeur, Tunisia, while the QA restaurant and delivery address were seeded with Houmt Souk, Djerba coordinates (`33.8758, 10.8575`). They were **not** simulated, mocked, or hardcoded.
- **Courier Location Service & Permissions (`CourierLocationService.kt`):**
  - Declared permissions: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `POST_NOTIFICATIONS`.
  - Uses `FUSED_PROVIDER` (API 31+) with `GPS_PROVIDER` / `NETWORK_PROVIDER` fallback, `minTimeMs = 5_000L`, `minDistanceM = 15f`, and a `4_000L` ms Firestore write throttle.
  - **Hardening added:** `CourierLocationService.isMockLocation(location)` (`location.isMock` on API 31+, `location.isFromMockProvider` on API < 31) now rejects simulated/mock GPS updates before writing to `orderTracking/{orderId}`.
  - Customer tracking verified: `android-client` `OrderRepository.observeOrderTracking` received `{courierId: "ErAF62dh...", lat: 33.9177491, lng: 8.1273805}` in real time.

### 8.2 Server-Side Order Validation & Online Payments Readiness
- **Current State:**
  - `CheckoutRepository.kt` re-fetches `restaurants/{restaurantId}`, `menuItems`, and `settings/delivery` from Firestore before computing `OrderPayloadBuilder.buildDraft(...)` (`subtotal`, `deliveryFee`, `total`, active restaurant check, and `available == true` item check).
  - `firestore.rules` enforces `clientId == auth.uid`, `status == 'PLACED'`, `courierId == null`, `paymentMethod == 'CASH'`, `restaurants/{id}.active == true`, `subtotal >= 0`, `deliveryFee >= 0`, and `total == subtotal + deliveryFee`.
  - **Gap:** `firestore.rules` cannot iterate dynamic `items` lists to verify each `priceSnapshot` against `menuItems/{id}.price` or recompute `deliveryFee` from `settings/delivery` and Haversine distance.
- **Recommended Trusted Solution:**
  - Replace direct client `orders/{id}` creation with a **Firebase Callable Cloud Function (`createOrder`)** (or Cloud Run endpoint) using Firebase Admin SDK to read `restaurants/{id}`, `menuItems/{id}`, and `settings/delivery`, compute `subtotal`, `deliveryFee`, and `total` server-side, and write `orders/{id}` with `allow create: if false;` for direct client writes.
  - **Billing requirement:** Requires upgrading `wakelni-c6fbd` from **Spark** to **Blaze** (pay-as-you-go; includes 2M Cloud Function invocations/month free tier).
  - **Online Payment Prerequisites (before enabling card/D17/Flouci payments):**
    1. Server-side `createOrder` & payment intent initialization (never trust client totals).
    2. Payment gateway webhook signature verification updating `paymentStatus` server-side (`allow update` locked to Admin SDK).
    3. Idempotency keys and server-side refund handling on `REJECTED` / `CANCELLED` orders.

### 8.3 FCM Notification Audit & Billing Estimate
- **Current Behavior:**
  - **Foreground / active listener:** **Verified working** via real-time Firestore `onSnapshot` -> local `NotificationManager` (`OrderStatusNotifier` in `android-client`, `CourierNotifier` in `android-courier`), respecting Android 13+ `POST_NOTIFICATIONS` and notification channels.
  - **Background / killed-app push:** `WakelniMessagingService` and `WakelniCourierMessagingService` are implemented and sync `fcmToken` to `users/{uid}`, **but no server-side FCM sender is deployed** because `wakelni-c6fbd` is on the Spark plan without Cloud Functions.
- **Required Backend Sender:**
  - Firestore-triggered Cloud Functions (`onDocumentWritten` on `orders/{orderId}`) using Firebase Admin SDK `messaging().send(...)` to dispatch data/notification payloads to `users/{uid}.fcmToken` (for customer status updates `ACCEPTED`, `REJECTED`, `PREPARING`, `READY`, `PICKED_UP`, `DELIVERED`, and for `READY` unassigned orders to online non-suspended `COURIER`s).
  - **Billing:** FCM delivery itself is free, but deploying Cloud Functions requires **Blaze** plan (pay-as-you-go with generous free tier).

---

## 9. Final Production Cleanup & Launch-Readiness Status

- **Backup created (git-ignored):** `backups/qa-backup-20261130/qa-backup.json` (4 QA restaurants, 14 menu items, 7 user profiles, order `VUNjoc458KL4mhndzPwe`, tracking doc).
- **Cleaned up:** 14 QA `menuItems` deleted, 7 QA Firebase Auth accounts deleted (`signInBlocked: true` verified), `QA — Saveurs Chez Fatma` deactivated (`active = false`), `Wakelni Test Restaurant` and Super Admin (`Welcome, Rayen Admin`) preserved intact.
- **Remaining QA items (Super Admin session expired mid-cleanup):** 3 QA restaurants (`4rfiMxjCkF9R7TVMdeUE`, `O7N1YTdEZyflW6Da5unH`, `rk2ANOKvWMGsoTWxhFBj`, all with 0 menu items), `orders/VUNjoc458KL4mhndzPwe`, `orderTracking/VUNjoc458KL4mhndzPwe`, and 7 orphaned `users/{uid}` docs.
- **Launch Decision:** **READY WITH LIMITATIONS** (see [WAKELNI-PRODUCTION-LAUNCH-CHECKLIST.md](file:///C:/Users/DELL/Documents/wakelni/WAKELNI-PRODUCTION-LAUNCH-CHECKLIST.md)).


