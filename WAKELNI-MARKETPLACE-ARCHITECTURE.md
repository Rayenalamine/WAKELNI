# WAKELNI — MARKETPLACE ARCHITECTURE

**Firebase Project:** `wakelni-c6fbd`  
**Applications:** `android-client` (`tn.wakelni.client`), `android-courier` (`tn.wakelni.courier`), `web` (Super Admin, Restaurant Admin, Partner Onboarding), `functions` (Trusted Cloud Functions backend)

---

## 1. System Overview

Wakelni is structured as a multi-tenant, role-isolated food delivery marketplace:
- **Customer App (`android-client`):** Discovery (cuisine categories, search, filters, sorting), product customization (options/extras/instructions), favorites, ratings/reviews, promo codes, map-based address selection, COD checkout (with future payment adapter), live order tracking, support issues, and reorder.
- **Courier App (`android-courier`):** Online/offline duty toggle, real-time delivery offers, atomic claiming, interactive pickup/delivery map + route/ETA, mock-GPS-hardened foreground location service, earnings & statements, and support reporting.
- **Web Portals (`web/`):**
  - **Public / Partner Onboarding (`/apply`):** "Become a Wakelni Partner" self-service application (`DRAFT` -> `SUBMITTED` -> `UNDER_REVIEW` -> `NEEDS_INFORMATION` -> `APPROVED` / `REJECTED` / `SUSPENDED`).
  - **Restaurant Admin (`/restaurant/*`):** Live order board with audio/visual alerts, prep-time & temporary closure, menu + options/extras + Storage media uploads, promotions, analytics, commission/payout statements.
  - **Super Admin (`/admin/*`):** Overview, restaurants & partner applications review, Djerba restaurant prospecting leads (`restaurantLeads`), commission & delivery zone configuration, couriers & performance, orders/disputes/refunds, financial ledger & COD reconciliation, support cases, audit logs.
- **Trusted Backend (`functions/`):** Server-authoritative TypeScript Cloud Functions for order pricing/creation, state machine transitions, atomic courier dispatch, commission/ledger calculation, FCM push dispatch, and payment-adapter webhooks (deployed only when Blaze billing is explicitly approved).

---

## 2. Map Provider Evaluation for Djerba, Tunisia

| Provider | Mobile & Web Free Tier | Geocoding & Routing Free Tier | Tunisia / Djerba Coverage | Cost Risk & Notes |
|---|---|---|---|---|
| **Google Maps Platform** | Per-SKU (10k Essentials / 5k Pro / 1k Enterprise/mo; no $200 universal credit since Mar 2025) | Routes & Places billed per SKU/field mask; Matrix billed per element | Best Arabic/French POI & street coverage | Billing card required; high overage ($32–$40/1k Places); strict quotas needed |
| **Mapbox** *(Recommended Primary)* | **25,000 MAU/mo** (Mobile), **50,000 loads/mo** (Web) | **100,000** Temp Geocoding + **100,000** Directions/mo | Strong OSM Djerba road network | Credit card required; no default hard cap (debounce & token restrictions required) |
| **MapLibre + OpenFreeMap** *(Zero-Key Vector Fallback)* | **Free & Open Source** (MIT/Apache); OpenFreeMap free commercial tiles | Tiles only (needs separate routing/geocoding API like ORS/Mapbox) | OSM Djerba roads | Zero SDK cost; OpenFreeMap has fair-use limits & no SLA |

### Selected Architecture: `MapProvider` Abstraction
All three apps use a provider-agnostic `MapProvider` interface (`geocode`, `reverseGeocode`, `computeRoute` -> polyline + distanceKm + etaMinutes, `isInServiceArea`).
- **Primary commercial adapter:** `MapboxMapProvider` (configured via `MAPBOX_ACCESS_TOKEN` / `VITE_MAPBOX_ACCESS_TOKEN` outside Git).
- **Zero-key / offline-safe fallback:** Interactive **MapLibre GL** map rendering (`org.maplibre.compose` / `maplibre-gl`) with explicit **"Routing/Geocoding API key required"** state when commercial keys are absent — never fabricating routes, ETAs, or coordinates.

---

## 3. Firestore & Storage Data Model

### Core Collections
- `users/{uid}`: `name`, `email`, `phone`, `role` (`SUPER_ADMIN | RESTAURANT_ADMIN | CLIENT | COURIER`), `restaurantId?`, `suspended`, `isAvailable?`, `activeOrderCount?`, `fcmToken?`, `favorites?`, `language`, `createdAt`.
- `restaurants/{id}`: `name`, `description`, `cuisineCategory`, `address`, `location`, `phone`, `openingHours`, `isTemporarilyClosed`, `prepTimeMinutes`, `logoUrl?`, `coverUrl?`, `ratingAvg`, `ratingCount`, `commissionRate`, `active`, `applicationId?`, `createdAt`.
  - `restaurants/{id}/menuItems/{itemId}`: `name`, `description`, `price`, `category`, `imageUrl?`, `available`, `optionGroups[]` (required/optional extras & price deltas).
- `restaurantApplications/{id}`: `applicantUid`, `restaurantName`, `contactName`, `phone`, `email`, `address`, `location`, `cuisineCategory`, `logoUrl?`, `coverUrl?`, `menuSampleUrls[]`, `businessDocUrl?`, `termsAccepted`, `proposedCommissionRate`, `status` (`DRAFT | SUBMITTED | UNDER_REVIEW | NEEDS_INFORMATION | APPROVED | REJECTED | SUSPENDED`), `reviewNotes?`, `reviewedBy?`, `createdAt`, `updatedAt`.
- `restaurantLeads/{id}`: Super-Admin-only prospecting records (`status: PROSPECT | CONTACTED | APPLIED | DECLINED`, `isPartner: false`, `orderingEnabled: false`, `ownerVerified: false`, `commissionRate: null`, `menu: []`, `sourceUrl`, `checkedAt`, `confidence`).
- `orders/{id}`: `clientId`, `clientName`, `clientPhone`, `restaurantId`, `courierId`, `items[]` (including selected options & special instructions), `promoCode?`, `discountAmount`, `subtotal`, `deliveryFee`, `serviceFee`, `smallOrderFee`, `taxAmount`, `total`, `deliveryAddress` (with `apartment`, `floor`, `instructions`), `paymentMethod` (`CASH`), `paymentStatus`, `status` (`PLACED | ACCEPTED | REJECTED | CANCELLED | PREPARING | READY | PICKED_UP | DELIVERED`), `statusHistory[]`, `createdAt`, `updatedAt`.
- `orderTracking/{orderId}`: `courierId`, `lat`, `lng`, `heading?`, `speed?`, `updatedAt` (retained only during active delivery; TTL/cleanup policy defined).
- `financialLedger/{entryId}`: Server-authored per-order financial breakdown (`orderId`, `restaurantId`, `courierId`, `subtotal`, `deliveryFee`, `serviceFee`, `discountAmount`, `customerTotal`, `commissionRate`, `restaurantCommission`, `restaurantNet`, `courierPayout`, `wakelniGrossRevenue`, `reconciliationStatus`, `createdAt`).
- `promotions/{id}`, `reviews/{id}`, `supportCases/{id}`, `deliveryZones/{id}`, `auditLogs/{id}`, `mediaAssets/{id}`.

---

## 4. Security & Billing Guardrails
- **Spark Plan (Current):** Hosting, Auth, Firestore, and Security Rules run on Spark. Cloud Functions (`functions/`) and Firebase Storage paid tiers are **not deployed** until the owner approves Blaze billing.
- **Rules Integrity:** `firestore.rules` and `storage.rules` enforce strict role, ownership, and state-machine invariants. No client can self-elevate to `SUPER_ADMIN`, `RESTAURANT_ADMIN`, or `APPROVED` partner, nor mutate `financialLedger` or another user's data.

