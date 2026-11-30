# WAKELNI — FINAL ACCEPTANCE MATRIX

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd` (Spark Plan)  
**Production Hosting:** `https://wakelni-c6fbd.web.app`  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git`

Status definitions:
- `VERIFIED` — tested successfully in the target environment.
- `IMPLEMENTED` — code exists and passes unit/emulator checks, target-environment verification pending.
- `BLOCKED` — requires owner action, billing approval, or external dependency.
- `NOT DONE` — work remains.
- `NOT APPLICABLE` — excluded by scope/plan.

| Area | Feature | Status | Evidence / Test Performed | Remaining Blocker |
| :--- | :--- | :--- | :--- | :--- |
| **Customer App (`android-client`)** | Auth, session, role check, EN/FR/AR RTL (`supportsRtl="true"`) | `IMPLEMENTED` | Unit tests + `assembleDebug` + `assembleRelease` + `bundleRelease` (`app-release.aab`) | Physical device smoke/release signing |
| **Customer App** | Discovery, search, cuisine/open/favorites/recents filters, sort | `IMPLEMENTED` | `RestaurantsScreen.kt`, `RestaurantViewModel.kt`, `RestaurantRepository.kt` | Physical device QA |
| **Customer App** | Dish details, option groups, extras, special instructions | `IMPLEMENTED` | `RestaurantDetailScreen.kt`, `CartViewModel.kt` | Physical device QA |
| **Customer App** | Map pin picker (`MapLibre GL JS` + `ServiceAreaValidator`) | `IMPLEMENTED` | `InteractiveMapCard.kt`, `AddressesScreen.kt`, `MapProviderTest.kt` | Optional Mapbox key for geocoding |
| **Customer App** | COD checkout, promo codes, service fee, min order, duplicate guard | `IMPLEMENTED` | `CheckoutScreen.kt`, `Pricing.kt`, `AddressAndCheckoutTest.kt` | Physical device QA |
| **Customer App** | Live courier map, GPS freshness, reorder, verified reviews, support | `IMPLEMENTED` | `OrderDetailScreen.kt`, `TrackingFreshnessHelper`, `rules.emulator.test.mjs` (9/9 PASS) | Physical Djerba GPS field test |
| **Courier App (`android-courier`)** | Auth, availability, atomic `READY` claim, pickup/delivery transitions | `IMPLEMENTED` | Unit tests + `assembleDebug` + `assembleRelease` + `bundleRelease` (`app-release.aab`) | Physical device QA |
| **Courier App** | Interactive delivery map, GPS freshness, mock-location rejection, auto-stop on offline/logout/terminal | `IMPLEMENTED` | `ActiveDeliveryScreen.kt`, `CourierLocationService.kt`, `DeliveryViewModel.kt`, `CourierMapProviderTest.kt` | Physical Djerba GPS field test |
| **Courier App** | Delivery history, earnings & COD cash breakdown, courier support | `IMPLEMENTED` | `DeliveryHistoryScreen.kt`, `CourierProfileScreen.kt` | Physical device QA |
| **Web Hosting (`wakelni-c6fbd.web.app`)** | Live production web portals (`/`, `/apply`, `/admin`, `/restaurant`) | `VERIFIED` | `npm run lint` (0 errors), `npm run build`, `firebase deploy --only hosting`, HTTP 200 verified | None |
| **Restaurant Admin Portal** | Profile, hours, pause/close toggle, prep time, menu CRUD, accept/reject with reason & prep time, `/restaurant/finances` | `VERIFIED` | `web` build + `firestore.rules` (9/9 PASS) + `test:e2e` (1/1 PASS) + deployed | Firebase Storage setup for direct photo uploads |
| **Super Admin Portal** | `/admin/applications` Review Dialog (`auditLogs`), `/admin/settings` Delivery Zones CRUD, `/admin/ledger` COD Reconciliation + Support + Audit tabs | `VERIFIED` | `web` build + `marketplace-logic.test.mjs` (2/2 PASS) + `test:rules` (9/9 PASS) + deployed | Firebase Storage setup for application doc uploads |
| **Djerba Marketplace** | 20 verified Djerba restaurant prospects (`PROSPECT`, `isPartner: false`, `orderingEnabled: false`) | `VERIFIED` | `djerbaLeadsData.ts`, `leadsService.ts`, Super Admin-only in `firestore.rules` | Owner outreach & business consent |
| **Firestore Security Rules** | Strict role isolation, COD invariants, verified `DELIVERED` reviews, leads isolation | `VERIFIED` | `npm run test:rules` (9/9 PASS) + deployed live to `wakelni-c6fbd` | None |
| **Maps & Commercial Routing** | `MapboxMapProvider` HTTP geocoding & directions | `BLOCKED` | Real MapLibre GL JS tiles work; Mapbox calls gated on missing token | Owner must configure Mapbox token |
| **Firebase Storage (`storage.rules`)** | Media uploads & `storage.rules` | `BLOCKED` | `firebase deploy --only storage` failed: Storage not initialized in Console | Owner must click **Get Started** in Firebase Storage Console |
| **Cloud Functions (`functions/`)** | `createOrder`, `claimDelivery`, `completeDelivery`, `sendOrderNotification`, `orderLogic.ts`, `pricing.ts` | `BLOCKED` | `npm run build` + `npm test` (8/8 PASS) | Owner must approve Blaze billing to deploy |
| **Online Payment Gateways** | Card / D17 / Konnect / Flouci checkout | `NOT APPLICABLE` | COD is the supported payment method until Blaze + backend verification are deployed | Blaze + gateway merchant credentials |
| **Play Store Release** | Signed `.aab`/`.apk` & Play Console rollout | `BLOCKED` | Unsigned release APKs & AABs built cleanly | Owner release `.jks` keystore & Play Console |
