# WAKELNI — PRODUCTION LAUNCH CHECKLIST

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd` (Spark Plan)  
**Web Production URL:** `https://wakelni-c6fbd.web.app`  
**Android Packages:** `tn.wakelni.client` (`android-client`), `tn.wakelni.courier` (`android-courier`)

---

## 1. Go / No-Go Decision

**Status: `READY WITH LIMITATIONS` (for Cash-on-Delivery pilot in Djerba / Tunisia)**

Wakelni is safe to launch for a **Cash-on-Delivery (COD)** pilot with **in-app foreground notifications**, provided the remaining QA audit-trail documents listed in Section 3 are cleared (optional) and the limitations in Section 2 are accepted for v1. It is **NOT READY** for **online payments** or **killed-app push notifications** without upgrading Firebase to the Blaze plan and deploying Cloud Functions.

---

## 2. Completed Checks

- [x] **Authentication & Role Isolation:**
  - Customer registration (`CLIENT`), login, logout, and session restoration verified on physical device `RF8M32MMTFV` against live `wakelni-c6fbd`.
  - Courier login (`COURIER` only), non-courier rejection, suspended-courier rejection, and no public courier registration verified in `android-courier` unit tests and live `wakelni-c6fbd`.
  - Super Admin (`/admin`) and Restaurant Admin (`/restaurant`) route guards verified; cross-restaurant order isolation verified live.
- [x] **Firestore Security Rules (`firestore.rules`):**
  - `npm run test:rules`: **7/7 PASS** (anonymous denial, owner-only addresses, menuItems isolation, full order lifecycle, append-only `statusHistory`, role/suspension enforcement).
  - `npm run test:e2e`: **1/1 PASS** (15-step Tunisian E2E lifecycle in Firestore Emulator).
- [x] **Live End-to-End Delivery Lifecycle (`wakelni-c6fbd` + `RF8M32MMTFV`):**
  - Complete `PLACED -> ACCEPTED -> PREPARING -> READY -> atomic claim -> PICKED_UP -> orderTracking -> DELIVERED` lifecycle executed and verified across Customer Android, Restaurant Admin Web, Courier Android, and Super Admin Web.
  - Concurrent second-courier claim rejected (`403 PERMISSION_DENIED`).
- [x] **GPS Hardening (`android-courier`):**
  - Real `fused` provider verified on `RF8M32MMTFV` (`location_mode=3`, `mock_location=0`).
  - `CourierLocationService.isMockLocation(...)` rejects mock/simulated GPS coordinates.
- [x] **Builds & Localization:**
  - `android-client`: `.\gradlew.bat test assembleDebug` **PASS**.
  - `android-courier`: `.\gradlew.bat test assembleDebug` **PASS**.
  - `web`: `npm run lint` (`0` errors) and `npm run build` **PASS**.
  - EN, FR, and AR (with RTL) supported across web and both Android apps.
- [x] **Secrets & Git Hygiene:**
  - `.gitignore` excludes `.env`, `google-services.json`, `local.properties`, `*.jks`, `*.keystore`, `web/.test-accounts.local.json`, and `backups/`.

---

## 3. QA Cleanup Status & Remaining Console Items

- **Backed up locally (git-ignored):** `backups/qa-backup-20261130/qa-backup.json` (4 QA restaurants, 14 menu items, 7 QA user profiles, order `VUNjoc458KL4mhndzPwe`, tracking doc).
- **Deleted / Deactivated:**
  - All 14 QA `menuItems` documents deleted.
  - All 7 QA Firebase Auth accounts (`qa.client.20261130@wakelni.test`, 4 `qa.rest.*@wakelni.test`, 2 `qa.courier*@wakelni.test`) deleted and verified `signInBlocked: true`.
  - `QA — Saveurs Chez Fatma` (`GLAGNugL8mDHmCFskrnd`) toggled inactive (`active = false`) in `/admin/restaurants` without touching `Wakelni Test Restaurant`.
- **Remaining QA Items (Super Admin session expired mid-cleanup; `orders` has `allow delete: if false`):**
  - 3 QA restaurant documents still have `active: true` (with **0 menu items**): `4rfiMxjCkF9R7TVMdeUE` (`QA — Dar Djerba Traditionnel`), `O7N1YTdEZyflW6Da5unH` (`QA — Street Food Houmt Souk`), `rk2ANOKvWMGsoTWxhFBj` (`QA — Pizzeria Midoun`) — toggle `Active` off in `/admin/restaurants` or delete via Firebase Console.
  - `orders/VUNjoc458KL4mhndzPwe` and `orderTracking/VUNjoc458KL4mhndzPwe` (cannot be deleted by client rules).
  - 7 orphaned `users/{uid}` profile docs for the deleted QA Auth accounts (`p8DKwSMffeSLtVTOi4wfP1Q9C1H3`, `6lTviJWCiHfl2VW3zgO2pyg1Ws12`, `i0qVVUOs2nZYG6INfm8itoAvXA93`, `UNUQzD2dXrZhPaXtMyKzlQFDyTl2`, `CfKZfRgNiTf0Ja72TtqCRIyx7ON2`, `ErAF62dhK1NBuZ93P55na3k8zN22`, `CNDqo6RmAdSYyM7trRz06E5Owfz2`).

---

## 4. Remaining Security Limitations & Launch Blockers

| Priority | Area | Limitation / Blocker | Required Action |
|---|---|---|---|
| **P1 (Before Online Payments)** | Order Pricing | `firestore.rules` checks `total == subtotal + deliveryFee`, not individual `menuItems` prices. | Upgrade to Blaze and deploy a callable Cloud Function `createOrder` using Admin SDK; set `allow create: if false` on `orders`. |
| **P1 (Before Online Payments)** | Payment Gateway | Only `CASH` (COD) is supported. | Implement server-side payment intent, webhook signature verification, idempotency keys, and server-side refund handling. |
| **P1 (Background Push)** | FCM Notifications | Spark plan has no Cloud Functions; notifications work in-app via Firestore listeners while active, not when apps are killed. | Upgrade to Blaze and deploy Firestore-triggered Cloud Functions (`orders/{orderId}`) sending FCM via Admin SDK. |
| **P2 (GPS Geographic Test)** | Courier GPS | Hardware GPS was verified on `RF8M32MMTFV` in Tozeur (`33.91775, 8.12738`) against a Djerba test order. | Perform one geographically co-located field test in Djerba with a signed release APK. |
| **P2 (Android Release)** | Signing & Play Store | Only debug APKs were built/installed; no release keystore is committed. | Generate a private upload keystore (keep out of Git), build signed AAB/APK, and verify `google-services.json` SHA-1/SHA-256 fingerprints in Firebase Console. |

---

## 5. Backup & Recovery Recommendations

1. Enable **scheduled Firestore backups** in Google Cloud / Firebase Console once on Blaze.
2. Keep `firestore.rules` under Git version control and run `npm run test:rules` + `npm run test:e2e` before every `firebase deploy --only firestore:rules`.
3. Store Android release keystores and `google-services.json` in an encrypted password manager / CI secret store (never in Git).
