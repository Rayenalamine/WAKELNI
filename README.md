# Wakelni (وكلني)

Food delivery platform for **Djerba, Tunisia**, built around a single shared Firebase project (Authentication & Cloud Firestore on the free Spark plan, with no custom server, no Cloud Functions, and no Cloud Storage).

- **Developer:** Rayen Al Amine
- **Client:** Abdelkader Maatallah

---

## Repository Structure

- `web/` — React + TypeScript + Vite + Material UI web application (Super Admin & Restaurant Admin portals)
- `design/tokens.json` — Single source of truth for light/dark colors, order status tokens, typography, spacing, radii, and elevation
- `firestore.rules` — Cloud Firestore security rules for all collections
- `firebase.json` — Firebase Hosting (`web/dist` with SPA rewrite), Firestore rules, and local Emulator configuration
- `.firebaserc` — Default Firebase project binding (`wakelni-c6fbd`)

---

## Prerequisites & Installation

- **Node.js** 18+ (tested with v22.20.0) and **npm**
- **Java JDK 17+** (required only for running the local Firestore Emulator tests)
- **Firebase CLI** (`npm install -g firebase-tools`)

Install web dependencies:

```bash
cd web
npm install
```

---

## Environment Configuration

1. Copy the template environment file:
   ```bash
   cp web/.env.example web/.env
   ```
2. Fill in your Firebase Web App credentials in `web/.env` (`VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_PROJECT_ID`, `VITE_FIREBASE_STORAGE_BUCKET`, `VITE_FIREBASE_MESSAGING_SENDER_ID`, `VITE_FIREBASE_APP_ID`).
3. **Never commit `web/.env`** — it is ignored by `.gitignore`.

Verify your Firebase project configuration (Email/Password Auth enabled + Firestore locked):

```bash
cd web
npm run verify:firebase
```

---

## Running & Testing Commands

Run all commands from `web/`:

| Command | Description |
| :--- | :--- |
| `npm run dev` | Start Vite development server (`http://localhost:5173`) |
| `npm run build` | Type-check (`tsc -b`) and build production bundle (`web/dist/`) |
| `npm run lint` | Run `oxlint` across the codebase |
| `npm run test:rules` | Run `@firebase/rules-unit-testing` suite against local Firestore Emulator |
| `npm run test:rules:live` | Test live `users` rules with a temporary user and automatic cleanup |
| `npm run test:i18n` | Verify `en.json`, `fr.json`, and `ar.json` key parity |
| `npm run check:contrast` | Verify WCAG 2.1 AA contrast (`>= 4.5:1`) for all light/dark tokens |
| `npm run dev:create-test-order -- <restaurantId>` | Create a temporary client + valid `PLACED` order for testing |
| `npm run dev:cleanup-test-data` | Delete temporary test order, user doc, and Auth user |

---

## Architecture

- **Service Layer (`web/src/services/*.ts`):** Wraps all Firebase Auth and Firestore calls (`authService`, `userService`, `restaurantService`, `menuService`, `orderService`, `orderQueryService`, `settingsService`, `adminUserService`). React components never import Firestore SDK methods directly.
- **Auth & Roles (`web/src/contexts/AuthContext.tsx`):** Subscribes to `onAuthStateChanged`, loads `users/{uid}`, enforces `SUPER_ADMIN` (`/admin/*`) and `RESTAURANT_ADMIN` (`/restaurant/*`) route guards, and signs out `CLIENT`/`COURIER` accounts with a mobile-app notice. Secondary Firebase app instances are used in `adminUserService` to provision `RESTAURANT_ADMIN` accounts without signing out the Super Admin.
- **Design System (`design/tokens.json` & `web/src/theme/theme.ts`):** Generates light and dark MUI themes from `design/tokens.json` with `Plus Jakarta Sans` (Latin) and `Cairo` (Arabic). The upcoming `android-client` and `android-courier` Kotlin Jetpack Compose apps will consume the same `design/tokens.json` values.
- **Internationalization (`web/src/i18n/`):** `react-i18next` supporting English (`en`), French (`fr`), and Arabic (`ar`) with automatic `dir="rtl"` and Emotion `stylis-plugin-rtl` support.

---

## Firestore Data Model & Order Lifecycle

- `users/{uid}` — `name`, `email`, `phone`, `role` (`SUPER_ADMIN` | `RESTAURANT_ADMIN` | `CLIENT` | `COURIER`), `restaurantId` (restaurant admins only), `suspended` (couriers, default `false`), `isAvailable`, `language`, `createdAt`
- `users/{uid}/addresses/{id}` — `label`, `street`, `city`, `location { lat, lng }`
- `restaurants/{id}` — `name`, `description`, `address`, `location { lat, lng }`, `phone`, `openingHours`, `imageUrl`, `active`, `createdAt`
- `restaurants/{id}/menuItems/{id}` — `name`, `description`, `price` (TND), `category`, `imageUrl`, `available`
- `orders/{id}` — `clientId`, `clientName`, `clientPhone`, `restaurantId`, `courierId` (`null` until taken), `items [{ menuItemId, nameSnapshot, priceSnapshot, quantity }]`, `subtotal`, `deliveryFee`, `distanceKm`, `total`, `deliveryAddress { label, street, city, location { lat, lng } }`, `paymentMethod` (`"CASH"`), `status`, `statusHistory [{ status, at, by }]`, `createdAt`, `updatedAt`
- `orderTracking/{orderId}` — `courierId`, `lat`, `lng`, `updatedAt`
- `settings/delivery` — `baseFee`, `pricePerKm`, `currency` (`"TND"`)

### Order State Machine

- `PLACED` → `ACCEPTED` or `REJECTED` (Restaurant Admin of that restaurant)
- `PLACED` → `CANCELLED` (Client who placed the order)
- `ACCEPTED` → `PREPARING` → `READY` (Restaurant Admin of that restaurant)
- Courier claims `READY` order while `courierId == null`
- `READY` → `PICKED_UP` → `DELIVERED` (Assigned Courier)

### Known Security Rules Limitation

Cloud Firestore Security Rules do not support loops (`for`/`map`) over arrays. Therefore, `firestore.rules` verifies `total == subtotal + deliveryFee`, `items.size() > 0`, and append-only `statusHistory` integrity on order creation/updates, but **cannot** recompute `subtotal` by summing `priceSnapshot * quantity` across `items`. Before introducing any financially sensitive operations (such as online payments or automated payouts), `subtotal` and `total` must be validated by trusted server-side logic (e.g., Cloud Functions).

---

## Deployment (Firebase Hosting & Rules)

From the repository root:

```bash
cd web && npm run build && cd ..
firebase deploy --only firestore:rules,hosting
```

---

## Screenshots

To capture screenshots locally into `web/screenshots/` (git-ignored), start `npm run dev` in `web/` and run:

```bash
cd web
node scripts/screenshots.mjs
node scripts/stage5-i18n-verify.mjs
```

| Screen | Placeholder |
| :--- | :--- |
| Login (Desktop Light) | `![Login Desktop Light](web/screenshots/login-light-1280.png)` |
| Login (Mobile Dark) | `![Login Mobile Dark](web/screenshots/login-dark-360.png)` |
| Login (Arabic RTL) | `![Login Arabic RTL](web/screenshots/stage5-login-ar-rtl-1280.png)` |
| Styleguide (Dev Only) | `![Design System Styleguide](web/screenshots/styleguide-light-1280.png)` |
