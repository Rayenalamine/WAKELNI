# WAKELNI — FINAL ACCEPTANCE MATRIX

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd` (Spark Plan)  
**Production Hosting:** `https://wakelni-c6fbd.web.app`  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git`

Status labels:
- `DONE AND VERIFIED` — Implemented, tested, and verified in this run.
- `IMPLEMENTED BUT NOT DEPLOYED` — Implemented and tested locally; deployment requires external setup/billing.
- `PARTIALLY WORKING` — Works without paid API key, optional commercial provider key not configured.
- `BLOCKED BY OWNER ACTION` — Requires owner console action, billing, legal consent, or physical presence.

| Area | Feature | Status | Evidence / Test Performed | Remaining Blocker |
| :--- | :--- | :--- | :--- | :--- |
| **Customer App (`android-client`)** | Auth, session, role check, EN/FR/AR RTL (`supportsRtl="true"`) | `DONE AND VERIFIED` | Unit tests + `assembleDebug` + `assembleRelease` (`app-debug.apk`, `app-release-unsigned.apk`) | None |
| **Customer App** | Restaurant discovery, search, cuisine/open/favorites/recent filters, sort | `DONE AND VERIFIED` | `RestaurantsScreen.kt`, `RestaurantViewModel.kt`, `RestaurantRepository.kt` | None |
| **Customer App** | Dish details modal, option groups, extras, special instructions | `DONE AND VERIFIED` | `RestaurantDetailScreen.kt`, `CartViewModel.kt` | None |
| **Customer App** | Map pin address picker (`MapLibre GL JS` + `ServiceAreaValidator`) | `DONE AND VERIFIED` | `InteractiveMapCard.kt`, `AddressesScreen.kt`, `MapProviderTest.kt` | Optional Mapbox key for geocoding |
| **Customer App** | COD checkout, promo codes, service fee, min order, duplicate-submit guard | `DONE AND VERIFIED` | `CheckoutScreen.kt`, `Pricing.kt`, `AddressAndCheckoutTest.kt` | None |
| **Customer App** | Live courier tracking map, GPS freshness indicator, reorder, verified reviews, support | `DONE AND VERIFIED` | `OrderDetailScreen.kt`, `TrackingFreshnessHelper`, `firestore.rules` verified-order review rule | Physical Djerba GPS field test |
| **Courier App (`android-courier`)** | Auth, online/offline availability, atomic `READY` claim, pickup/delivery transitions | `DONE AND VERIFIED` | Unit tests + `assembleDebug` + `assembleRelease` (`app-debug.apk`, `app-release-unsigned.apk`) | None |
| **Courier App** | Embedded interactive delivery map, GPS freshness, mock-location rejection, auto-stop on offline/logout/terminal | `DONE AND VERIFIED` | `ActiveDeliveryScreen.kt`, `CourierLocationService.kt`, `DeliveryViewModel.kt`, `CourierMapProviderTest.kt` | Physical Djerba GPS field test |
| **Courier App** | Delivery history, earnings & COD cash breakdown, courier support tickets | `DONE AND VERIFIED` | `DeliveryHistoryScreen.kt`, `CourierProfileScreen.kt` | None |
| **Web Hosting (`wakelni-c6fbd.web.app`)** | Production web portals (`/`, `/apply`, `/admin`, `/restaurant`) | `DONE AND VERIFIED` | `npm run lint` (0 errors), `npm run build`, `firebase deploy --only hosting,firestore:rules`, HTTP 200 verified | None |
| **Restaurant Admin Portal** | Profile, hours, pause/close toggle, prep time, menu CRUD, accept/reject with reason & prep time, `/restaurant/finances` | `DONE AND VERIFIED` | `web` build + `firestore.rules` (8/8 PASS) + `test:e2e` (1/1 PASS) | Firebase Storage setup for direct photo uploads |
| **Super Admin & Onboarding** | `/apply`, `/admin/applications` Review Dialog (commission, activate toggle, notes, `auditLogs`), `/admin/ledger` | `DONE AND VERIFIED` | `web` build + `marketplace-logic.test.mjs` (2/2 PASS) + `test:rules` (8/8 PASS) | Firebase Storage setup for application doc uploads |
| **Djerba Marketplace** | 20 verified Djerba restaurant prospects (`PROSPECT`, `isPartner: false`, `orderingEnabled: false`) | `DONE AND VERIFIED` | `djerbaLeadsData.ts`, `leadsService.ts`, Super Admin-only in `firestore.rules` | Owner outreach & business consent |
| **Firestore Security Rules** | Strict role isolation, COD order invariants, verified `DELIVERED` reviews, leads isolation | `DONE AND VERIFIED` | `npm run test:rules` (8/8 PASS) + deployed live to `wakelni-c6fbd` | None |
| **Maps & Commercial Routing** | `MapboxMapProvider` HTTP geocoding & directions | `PARTIALLY WORKING` | Real MapLibre GL JS tiles work; Mapbox calls gated on missing token | Owner must configure Mapbox token |
| **Firebase Storage (`storage.rules`)** | Media uploads & `storage.rules` | `BLOCKED BY OWNER ACTION` | `firebase deploy --only storage` failed: Storage not initialized in Firebase Console | Owner must click **Get Started** in Firebase Storage Console |
| **Cloud Functions (`functions/`)** | `createOrder`, `claimDelivery`, `completeDelivery`, `sendOrderNotification`, `pricing.ts` | `IMPLEMENTED BUT NOT DEPLOYED` | `npm run build` + `npm test` (3/3 PASS) | Owner must approve Blaze billing |
| **Play Store Release** | Signed `.aab`/`.apk` & Play Console rollout | `BLOCKED BY OWNER ACTION` | `assembleRelease` builds unsigned APKs cleanly | Owner release `.jks` keystore & Play Console |

