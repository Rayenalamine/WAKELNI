# WAKELNI — END-TO-END INTEGRATION, AUTHENTICATION & QA REPORT

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd`  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git`  
**Physical Test Device:** `RF8M32MMTFV` (Android, connected via ADB)

---

## 1. Executive Summary

Both critical customer authentication blockers reported on the physical Android device have been diagnosed, fixed, rebuilt, re-installed, and verified on `RF8M32MMTFV` against live `wakelni-c6fbd`:
- **Fresh registration** now creates the Firebase Auth account and `users/{uid}` (`CLIENT`) profile and transitions cleanly into `RestaurantsScreen` with **zero** `PERMISSION_DENIED` errors.
- **Logout and re-login** with the newly created credentials now resets all ViewModels and navigation state cleanly and loads `RestaurantsScreen` without errors.

All automated Android unit tests, debug APK builds, web TypeScript/lint/production builds, Firestore Emulator security rules tests (`7/7`), and the full 15-step Tunisian end-to-end lifecycle test in the Firestore Emulator (`1/1`) **PASS**.

Live seeding of multi-restaurant Tunisian menus and live `RESTAURANT_ADMIN` / `COURIER` provisioning in `wakelni-c6fbd` remain **BLOCKED** by the absence of `SUPER_ADMIN` credentials / expired Firebase CLI OAuth in this workspace (documented below; zero security rules were weakened).

---

## 2. Authentication Root Causes & Fixes

### Root Cause 1 — `PERMISSION_DENIED` Immediately After Registration
- **Files:** `android-client/app/src/main/java/tn/wakelni/client/ui/viewmodel/RestaurantViewModel.kt`, `android-client/app/src/main/java/tn/wakelni/client/MainActivity.kt`
- **Cause:** `RestaurantViewModel` was instantiated at the root of `WakelniClientRoot` **before** authentication, and its `init {}` block immediately called `repository.observeActiveRestaurants()`. Because `firestore.rules` line 105 requires `isSignedIn()` to read `restaurants`, Firestore rejected the listener at startup with `PERMISSION_DENIED: Missing or insufficient permissions` and closed the listener. `RestaurantViewModel` cached that error and never restarted the listener when `currentProfile` became non-null after registration or sign-in.
- **Fix:** Removed `init {}` auto-subscription from `RestaurantViewModel`, added `bindUser(uid: String?)` (matching `AddressViewModel` and `OrdersViewModel`), and bound `restaurantViewModel.bindUser(currentProfile?.id)` inside `LaunchedEffect(currentProfile?.id)` in `MainActivity.kt`.

### Root Cause 2 — Logout & Re-Login Failures / Unclear Errors
- **Files:** `android-client/app/src/main/java/tn/wakelni/client/MainActivity.kt`, `android-client/app/src/main/java/tn/wakelni/client/data/repository/AuthRepository.kt`, `android-client/app/src/main/java/tn/wakelni/client/ui/viewmodel/AuthViewModel.kt`
- **Cause:**
  1. `WakelniClientRoot` shared a single `rememberNavController()` across two conditional `NavHost`s (`login`/`register` vs `restaurants` graph), leaving a stale `NavController` backstack/graph after logout.
  2. `onSignOut` did not unbind `restaurantViewModel`, `addressViewModel`, or `ordersViewModel`.
  3. `AuthRepository` caught all Firebase Auth exceptions as `AuthErrorReason.OTHER` (returning raw or generic `"Unexpected error"` text), did not check `profile.suspended`, and did not remove `fcmToken` on sign-out.
- **Fix:**
  1. Separated `authNavController` and `navController` inside their respective unauthenticated/authenticated branches in `MainActivity.kt`.
  2. Cleared all ViewModels (`restaurantViewModel`, `addressViewModel`, `ordersViewModel`, `cartViewModel`, `checkoutViewModel`) on `onSignOut`.
  3. Added `ClientAuthValidator` and typed `AuthErrorReason` mappings (`INVALID_CREDENTIALS`, `EMAIL_ALREADY_IN_USE`, `NETWORK_ERROR`, `ACCOUNT_SUSPENDED`, `PROFILE_MISSING`, `ROLE_NOT_CLIENT`) with localized EN/FR/AR messages, plus best-effort `fcmToken` cleanup on `signOut()`.

---

## 3. Exact Files Changed

- `android-client/app/src/main/java/tn/wakelni/client/ui/viewmodel/RestaurantViewModel.kt`
- `android-client/app/src/main/java/tn/wakelni/client/MainActivity.kt`
- `android-client/app/src/main/java/tn/wakelni/client/data/repository/AuthRepository.kt`
- `android-client/app/src/main/java/tn/wakelni/client/ui/viewmodel/AuthViewModel.kt`
- `android-client/app/src/main/res/values/strings.xml`, `values-fr/strings.xml`, `values-ar/strings.xml`
- `android-client/app/src/test/java/tn/wakelni/client/ClientAuthRegressionTest.kt`
- `web/scripts/e2e-lifecycle.emulator.test.mjs`
- `web/package.json`
- `.gitignore` (added `web/.test-accounts.local.json`)
- `WAKELNI-END-TO-END-QA-REPORT.md`

---

## 4. Firebase Security Findings

- `firestore.rules` enforces:
  - `users/{userId}`: owner read/create (`CLIENT`/`COURIER`, `suspended == false`, no `restaurantId`), owner update excluding `['role', 'restaurantId', 'suspended']`.
  - `restaurants/{restaurantId}` and `menuItems/{itemId}`: signed-in read (`active == true` or admin); `SUPER_ADMIN` / `RESTAURANT_ADMIN` write.
  - `orders/{orderId}`: strict role-based transitions (`PLACED` by `CLIENT`, `ACCEPTED`/`REJECTED`/`PREPARING`/`READY` by own `RESTAURANT_ADMIN`, atomic claim `READY && courierId == null` by `isNonSuspendedCourier()`, `READY -> PICKED_UP -> DELIVERED` by assigned non-suspended `COURIER`).
  - `orderTracking/{orderId}`: writes restricted to assigned `isNonSuspendedCourier()` while order status is `READY` or `PICKED_UP`; reads restricted to order's `clientId` or `SUPER_ADMIN`.
- No security rules were weakened or modified.

---

## 5. Seeded Restaurants & Menu Items

### Firestore Emulator (`web/scripts/e2e-lifecycle.emulator.test.mjs`) — **PASS (Seeded & Tested)**
- **Dar Djerba Traditionnel** (`rest-dar-djerba`): Couscous with lamb (`22.500 TND`), Couscous with fish (`24.000 TND`), Lablabi (`6.500 TND`), Ojja merguez (`13.000 TND`).
- **Street Food Houmt Souk** (`rest-street-houmt`): Kafteji (`8.500 TND`), Chapati tunisien (`6.000 TND`), Mlewi (`5.500 TND`), Fricassé (`2.500 TND`).
- **Pizzeria Midoun** (`rest-pizzeria-midoun`): Tunisian brik with egg (`4.500 TND`), Tunisian pizza (`15.500 TND`), Tunisian salad (`5.000 TND`).
- **Saveurs Chez Fatma** (`rest-chez-fatma`): Makrouna (`16.000 TND`), Bambalouni (`2.000 TND`), Assida zgougou (`9.000 TND`, `available: false`).

### Live `wakelni-c6fbd` — **BLOCKED (Requires Super Admin / Admin SDK)**
- Observed existing live active restaurant on `RF8M32MMTFV`: `Wakelni Test Restaurant` (`Houmt Souk, Djerba`).
- Seeding additional live restaurants/menus requires `SUPER_ADMIN` credentials or a Firebase Admin service account (unavailable in workspace).

---

## 6. Test Accounts Created & Roles

- **Live `wakelni-c6fbd` (`CLIENT`):** `qa.client.20261130@wakelni.test` (registered and verified on device `RF8M32MMTFV`; credentials stored locally in git-ignored `web/.test-accounts.local.json`).
- **Firestore Emulator (`e2e-lifecycle.emulator.test.mjs`):** `SUPER_ADMIN` (`super-admin-1`), `RESTAURANT_ADMIN` (`rest-admin-1`, `rest-admin-2`), `CLIENT` (`client-qa-1`, `client-qa-2`), `COURIER` (`courier-1`, `courier-2`, `courier-suspended`).
- **Live `RESTAURANT_ADMIN` / `COURIER` provisioning:** **BLOCKED** pending Super Admin login in web portal (`/admin`).

---

## 7. Complete Lifecycle Test Results

| Check | Environment | Status |
|---|---|---|
| Fresh Customer registration -> `RestaurantsScreen` (no `PERMISSION_DENIED`) | Physical Device `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| Customer logout -> re-login with same credentials -> `RestaurantsScreen` | Physical Device `RF8M32MMTFV` + Live `wakelni-c6fbd` | **PASS** |
| 15-step Tunisian E2E lifecycle (`PLACED -> ACCEPTED -> PREPARING -> READY -> claim -> PICKED_UP -> orderTracking -> DELIVERED -> history`) | Firebase Firestore Emulator (`npm run test:e2e`) | **PASS (1/1)** |
| Cross-role, conflict claim, suspended courier, and post-`DELIVERED` tracking rejection | Firebase Firestore Emulator (`npm run test:e2e` & `test:rules`) | **PASS** |
| Live multi-role physical-device + web portal E2E run | Live `wakelni-c6fbd` | **BLOCKED** (needs Super Admin credentials to provision live restaurant admin & courier) |

---

## 8. Android Build & Unit Test Results

- `android-client`: `.\gradlew.bat test assembleDebug` -> **PASS** (`BUILD SUCCESSFUL`, all unit tests including `ClientAuthRegressionTest` passed, debug APK built & installed on `RF8M32MMTFV`).
- `android-courier`: `.\gradlew.bat test assembleDebug` -> **PASS** (`BUILD SUCCESSFUL`, all unit tests passed, debug APK built & installed on `RF8M32MMTFV`).

---

## 9. Web Build & Lint Results

- `npm run lint` (`oxlint`): **PASS** (`0` errors, `9` pre-existing warnings).
- `npm run build` (`tsc -b && vite build`): **PASS** (built in `2.50s`).

---

## 10. Security Test Results

- `npm run test:rules` (Firestore Emulator): **PASS (`7/7`)**.
- `npm run test:e2e` (Firestore Emulator): **PASS (`1/1`)**.

---

## 11. Physical-Device Test Results (`RF8M32MMTFV`)

- `tn.wakelni.client` installed via `adb install -r`: **PASS**.
- `tn.wakelni.courier` installed via `adb install -r`: **PASS**.
- Fresh registration (`qa.client.20261130@wakelni.test`), transition to `RestaurantsScreen`, loading `Wakelni Test Restaurant`, logout, and re-login verified via `uiautomator dump` + `logcat` with zero crashes and zero `PERMISSION_DENIED` errors: **PASS**.
- Physical-device Courier GPS tracking and killed-app FCM push: **NOT EXECUTED** (requires live Super Admin-provisioned courier account + Blaze Cloud Functions for killed-app FCM).

---

## 12. Remaining Blockers & Production-Readiness Assessment

1. **[P0] Live Test Data & Privileged Accounts:** Sign in as Super Admin on `https://wakelni-c6fbd.web.app/admin` to seed the Tunisian restaurants/menus and provision live `RESTAURANT_ADMIN` and `COURIER` test accounts.
2. **[P1] Killed-App FCM Push Notifications:** Project is on Spark plan without Cloud Functions; foreground Firestore-listener notifications work while apps are active, but background/killed-app push requires upgrading to Blaze and deploying Cloud Functions.
3. **[P1] Server-Side Price Verification:** `firestore.rules` validates `total == subtotal + deliveryFee`; server-side Cloud Function validation against `menuItems` prices is recommended before public launch.
