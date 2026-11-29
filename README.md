# Wakelni

Food delivery platform for Djerba, Tunisia.

- **Developer:** Rayen Al Amine
- **Client:** Abdelkader Maatallah

## Repository Structure

- `web/` — React + TypeScript + Vite + Material UI web application (Super Admin & Restaurant Admin portals)
- `design/tokens.json` — Shared design tokens (colors, order status hues, typography, spacing, radius, elevation)
- `firebase.json` — Firebase Hosting and Firestore configuration
- `firestore.rules` — Cloud Firestore security rules

## Design System

All colors, typography, spacing, corner radii, and elevation values live in [`design/tokens.json`](design/tokens.json) as the single source of truth:

- **Web Theme Generation:** [`web/src/theme/theme.ts`](web/src/theme/theme.ts) imports `design/tokens.json` directly and builds the Material UI `Theme` for both `light` and `dark` modes, including WCAG AA order status chip tokens and logical CSS spacing. Run `npm run check:contrast` inside `web/` to verify all text/background pairs meet WCAG AA (≥ 4.5:1).
- **Android Reuse (Kotlin):** The upcoming `android-client` and `android-courier` Jetpack Compose apps will read the same `design/tokens.json` values (colors, typography scale, spacing, and shapes) to generate their `ColorScheme`, `Typography`, and `Shapes` so all three Wakelni interfaces share one cohesive visual identity.

## Setup

*(Full setup, architecture, and deployment instructions will be completed in Stage 6.)*

### Verify Firebase Configuration

From `web/`, after copying `.env.example` to `.env` and filling in your Firebase config, run:

```bash
npm run verify:firebase
```

This checks that all `VITE_FIREBASE_*` variables are set, Email/Password Auth is enabled, and Cloud Firestore exists and is locked by security rules.

## Firestore Data Model

- `users/{uid}` — `name`, `email`, `phone`, `role` (`SUPER_ADMIN` | `RESTAURANT_ADMIN` | `CLIENT` | `COURIER`), `restaurantId` (restaurant admins only), `suspended` (couriers, default `false`), `isAvailable` (couriers), `language`, `createdAt`
- `users/{uid}/addresses/{id}` — `label`, `street`, `city`, `location { lat, lng }`
- `restaurants/{id}` — `name`, `description`, `address`, `location { lat, lng }`, `phone`, `openingHours`, `imageUrl`, `active`, `createdAt`
- `restaurants/{id}/menuItems/{id}` — `name`, `description`, `price` (TND), `category`, `imageUrl`, `available`
- `orders/{id}` — `clientId`, `clientName`, `clientPhone`, `restaurantId`, `courierId` (`null` until taken), `items [{ menuItemId, nameSnapshot, priceSnapshot, quantity }]`, `subtotal`, `deliveryFee`, `distanceKm`, `total`, `deliveryAddress { label, street, city, location { lat, lng } }`, `paymentMethod` (`"CASH"`), `status`, `statusHistory [{ status, at, by }]`, `createdAt`, `updatedAt`
- `orderTracking/{orderId}` — `courierId`, `lat`, `lng`, `updatedAt`
- `settings/delivery` — `baseFee`, `pricePerKm`, `currency` (`"TND"`)

### Known Security Rules Limitation

Cloud Firestore Security Rules do not support loops (`for`/`map`) over arrays. Therefore, `firestore.rules` verifies `total == subtotal + deliveryFee`, `items.size() > 0`, and append-only `statusHistory` integrity on order creation/updates, but **cannot** recompute `subtotal` by summing `priceSnapshot * quantity` across `items`. Before introducing any financially sensitive operations (such as online payments or automated payouts), `subtotal` and `total` must be validated by trusted server-side logic (e.g., Cloud Functions).

