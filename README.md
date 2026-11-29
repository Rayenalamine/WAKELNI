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

