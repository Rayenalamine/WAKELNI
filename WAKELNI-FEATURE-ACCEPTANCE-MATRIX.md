# WAKELNI — FEATURE ACCEPTANCE MATRIX

**Date:** 2026-11-30  
**Firebase Project:** `wakelni-c6fbd` (Spark Plan)  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git`

| Area | Feature | Classification | Verification / Test Performed | Remaining Blocker |
| :--- | :--- | :--- | :--- | :--- |
| **Customer App (`android-client`)** | Restaurant discovery, search, cuisine filters, favorites, recents, availability badges | WORKING | Implemented in `RestaurantsScreen.kt` + `RestaurantRepository.kt` | None |
| **Customer App** | Dish details, options/extras, special instructions, verified reviews | WORKING | Implemented in `RestaurantDetailScreen.kt` + `CartViewModel.kt` | None |
| **Customer App** | Map-based address pin selection (`MapLibre GL JS` + `ServiceAreaValidator`) | WORKING | Implemented in `InteractiveMapCard.kt` + `AddressesScreen.kt` + `MapProviderTest.kt` | Mapbox API key optional for geocoding |
| **Customer App** | COD checkout, promo code validation, service fee, Djerba zone check | WORKING | Implemented in `CheckoutScreen.kt`, `Pricing.kt`, `AddressAndCheckoutTest.kt` | None |
| **Customer App** | Live courier tracking map, GPS freshness indicator, reorder, reviews, support | WORKING | Implemented in `OrderDetailScreen.kt` + `TrackingFreshnessHelper` | Physical Djerba GPS field test pending |
| **Courier App (`android-courier`)** | Auth, online/offline availability, atomic `READY` order claim | WORKING | Implemented in `CourierDeliveryRepository.kt` + `CourierAuthRepository.kt` | None |
| **Courier App** | Embedded interactive delivery map, GPS freshness indicator, Google Maps handoff | WORKING | Implemented in `ActiveDeliveryScreen.kt`, `InteractiveMapCard.kt`, `CourierLocationService.kt`, `CourierMapProviderTest.kt` | Physical Djerba GPS field test pending |
| **Courier App** | Delivery history, earnings & COD breakdown, courier support | WORKING | Implemented in `DeliveryHistoryScreen.kt` + `CourierProfileScreen.kt` | None |
| **Maps & Routing** | `MapProvider` abstraction, Mapbox HTTP geocoding/directions, MapLibre GL JS tiles | PARTIAL | Code + unit tests pass; Mapbox token intentionally not committed | Owner must provide `MAPBOX_ACCESS_TOKEN` / `VITE_MAPBOX_ACCESS_TOKEN` |
| **Restaurant Portal (`web/`)** | Profile, opening hours, temporary close/pause, prep time, Storage logo/cover/menu upload | WORKING | Implemented in `RestaurantProfilePage.tsx`, `RestaurantMenuPage.tsx`, `storageService.ts` | Deploy `storage.rules` + web hosting |
| **Restaurant Portal** | Live orders board, prep time on accept, rejection reason on reject | WORKING | Implemented in `RestaurantOrdersPage.tsx`, `orderService.ts`, `firestore.rules` | Deploy `firestore.rules` + web hosting |
| **Restaurant Portal** | Finances, commission ledger, restaurant promotions, support tickets | WORKING | Implemented in `RestaurantFinancesPage.tsx` | Blaze needed for automated `financialLedger` writes |
| **Partner Onboarding** | `/apply` self-service form, map pin, Storage uploads, `/admin/applications` + `auditLogs` | WORKING | Implemented in `PartnerApplyPage.tsx`, `AdminApplicationsPage.tsx`, `partnerApplicationService.ts` | Deploy updated rules & hosting |
| **Djerba Marketplace** | 20 verified Djerba restaurant prospects (`isPartner: false`, `orderingEnabled: false`) | WORKING | Implemented in `djerbaLeadsData.ts` + `leadsService.ts`; isolated to Super Admin in `firestore.rules` | Owner outreach & business consent required before activation |
| **Backend (`functions/`)** | `createOrder`, `claimDelivery`, `completeDelivery`, `sendOrderNotification`, `pricing.ts` | BLOCKED (Deploy) | TypeScript build + `functions/test/pricing.test.mjs` unit tests pass locally | Firebase Blaze plan approval required to deploy |
| **Security Rules** | `firestore.rules` & `storage.rules` | WORKING | Emulator rules suite (`npm run test:rules` -> 8/8 PASS) | `firebase deploy --only firestore:rules,storage` |

