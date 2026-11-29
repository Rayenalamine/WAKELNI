# Wakelni — Final Production Readiness Audit

**Date:** 2026-11-29  
**Production URL:** https://wakelni-c6fbd.web.app  
**Firebase Project:** `wakelni-c6fbd`  
**Audit Status:** **GO** (Ready for Android Development)

---

## 1. Verified Features

### Web Application (`web/`)
- **Authentication & Role Routing:** Single `/login` page with client-side validation, password visibility toggle, friendly Firebase error mapping, password reset dialog (FR-05), role-based redirect (FR-04), `RequireAuth` / `RequireRole` guards, `403 Unauthorized`, `404 Not Found`, and automatic sign-out for `CLIENT` / `COURIER` mobile roles.
- **Super Admin Portal (`/admin/*`):**
  - Overview KPIs (`StatCard`s for total restaurants, active restaurants, couriers, orders today).
  - Restaurants CRUD with search, status filter, Djerba coordinate validation, `https://` image URL validation, and soft deactivate/reactivate (`ConfirmDialog`) (FR-10).
  - Restaurant Admin provisioning using a secondary Firebase app instance (`createRestaurantAdminAccount`) with Auth rollback on Firestore write failure (FR-11).
  - Delivery Fee configuration (`settings/delivery`) with `>= 0` validation and 5 km fee preview rounded to `0.100 TND` (FR-12).
  - Courier management table with suspend/reactivate `ConfirmDialog` (FR-13).
  - Real-time Orders view (`onSnapshot`, latest 200) with client-side status and restaurant filters (FR-14).
- **Restaurant Admin Portal (`/restaurant/*`):**
  - Overview KPIs (`StatCard`s for New, In Progress, Ready, Delivered Today).
  - Menu CRUD grouped by category, search, `TND` (`<= 3` decimals) validation, availability toggle, and `ConfirmDialog` delete (FR-20/21/22).
  - Live 4-column Orders Board (`New`, `In Progress`, `Ready`, `History`) with new-order arrival alert and `orderService.transitionOrder()` (FR-23/24/25).
  - Restaurant profile editing restricted to `phone` and `openingHours` (FR-26).
- **Design System & Internationalization:**
  - Single source of truth [`design/tokens.json`](design/tokens.json) generating light and dark MUI themes with `38/38` WCAG AA (`>= 4.5:1`) contrast pass.
  - English (`en`), French (`fr`), and Arabic (`ar` with `dir="rtl"` and Emotion `stylis-plugin-rtl`) across navigation, headers, forms, tables, and dialogs (FR-70).

---

## 2. Security & Deployment Audit Results

- **Firestore Security Rules (`firestore.rules`):**
  - `7/7` `@firebase/rules-unit-testing` Emulator test suites passed (covering anonymous denies, owner-only `addresses`, `menuItems` isolation, full `PLACED → DELIVERED` lifecycle + `orderTracking`, append-only `statusHistory` protection via list slicing, invalid order rejections, and cross-role/state-skip negative cases).
  - Role lookup is always derived from `users/{request.auth.uid}` via `get()`, never from client-supplied request fields.
  - `orders` cannot be deleted by clients (`allow delete: if false`).
  - All unlisted collections are denied by default.
- **Authentication & Super Admin Protection:**
  - Self-registration is restricted to `CLIENT` or `COURIER` (`suspended == false`, no `restaurantId`).
  - Only `SUPER_ADMIN` can create `RESTAURANT_ADMIN` (requiring an existing `restaurants/{restaurantId}`), suspend couriers, or modify `settings/delivery`.
  - Verified `admin.test@wakelni.tn` (`SUPER_ADMIN`) is active on `wakelni-c6fbd`.
- **Cleanliness & Secrets:**
  - `web/.env` is ignored by `.gitignore` and never committed; `web/.env.example` contains placeholders only.
  - Temporary acceptance test scripts and test records (`Accept Bistro ...`, temporary RA/client/order) were deleted.
- **Queries & Indexes:**
  - `orders` queries use single-field `orderBy('createdAt', 'desc')` (Admin) or single-field `where('restaurantId', '==', restaurantId)` with client-side sorting (Restaurant), avoiding composite index failures.
  - `users` queries (`role == 'COURIER'` and `role == 'RESTAURANT_ADMIN' && restaurantId == ...`) executed cleanly in production without index errors.
- **Error, Loading, Empty & Responsive States:**
  - All data views implement `TableSkeleton` loading states, `EmptyState` placeholders, `Alert` error banners, and `ConfirmDialog` confirmations.
  - Visual inspection of desktop (`1280×800`) and mobile (`360×800`, including Arabic RTL) screenshots confirmed `overflow=false` and clean alignment.

---

## 3. Outstanding Issues & Known Limitations

1. **Subtotal Calculation Limitation (Spark Plan):** Firestore Security Rules cannot loop over `orders.items` to recompute `subtotal` from `priceSnapshot * quantity`. Rules enforce `subtotal >= 0`, `deliveryFee >= 0`, and `total == subtotal + deliveryFee`. Trusted server-side validation (e.g., Cloud Functions) must be added before enabling online payments or automated payouts.
2. **Array Timestamp Limitation:** `orderService.transitionOrder()` uses `Timestamp.now()` inside `arrayUnion()` for `statusHistory` entries because Firestore forbids `serverTimestamp()` inside arrays, while `updatedAt` uses `serverTimestamp()`.
3. **Production Trial Account Note:** `admin.test@wakelni.tn` remains active as the `SUPER_ADMIN` account in `wakelni-c6fbd` for ongoing testing; replace or remove it before public launch.
4. **Non-blocking Lint Warnings:** `oxlint` reports `9` non-blocking warnings (fast-refresh exports and React Compiler hints) with `0` errors.

---

## 4. Android Integration Requirements (`android-client` & `android-courier`)

Both Kotlin Android apps must share the existing Firebase project (`wakelni-c6fbd`) and adhere strictly to the following contracts:

1. **User Registration (`users/{uid}`):**
   - Create `users/{uid}` immediately after Firebase Auth sign-up with `role: "CLIENT"` or `"COURIER"`, `suspended: false`, and **no** `restaurantId` field.
2. **Order Creation (`orders/{id}` — Client App):**
   - Must include: `clientId == auth.uid`, `clientName` (string), `clientPhone` (string), `restaurantId` (active restaurant), `courierId: null`, `paymentMethod: "CASH"`, `status: "PLACED"`, `items` (non-empty list of `{ menuItemId, nameSnapshot, priceSnapshot, quantity }`), `subtotal >= 0`, `deliveryFee >= 0`, `total == subtotal + deliveryFee`, `deliveryAddress { label, street, city, location { lat, lng } }`, and `statusHistory` with **exactly 1** entry `{ status: "PLACED", at, by: auth.uid }`.
   - Client cancellation is allowed only while `status == "PLACED"` (`PLACED -> CANCELLED`), updating only `status`, `updatedAt`, and appending to `statusHistory`.
3. **Courier Claim & Delivery (`orders/{id}` & `orderTracking/{orderId}` — Courier App):**
   - Claiming an untaken `READY` order must use a **Firestore Transaction** updating only `courierId = auth.uid` and `updatedAt` while `courierId == null`.
   - Advancing `READY -> PICKED_UP -> DELIVERED` must update only `status`, `updatedAt`, and append 1 entry to `statusHistory` (`by: auth.uid`).
   - Writing live coordinates to `orderTracking/{orderId}` (`courierId == auth.uid`, numeric `lat`, `lng`, `updatedAt`) is allowed only while the order is `READY` or `PICKED_UP`.
4. **Shared Design Tokens:**
   - Reuse `design/tokens.json` for Jetpack Compose `ColorScheme`, `Typography` (`Plus Jakarta Sans` / `Cairo`), `Shapes`, and `OrderStatus` badge colors.

---

## 5. Final Recommendation

**GO** — The Wakelni web platform, Firestore security rules, design tokens, and production Hosting deployment (`https://wakelni-c6fbd.web.app`) are verified, stable, and ready for Android (`android-client` and `android-courier`) development.

