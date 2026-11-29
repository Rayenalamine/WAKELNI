# Wakelni

Food delivery platform for Djerba, Tunisia.

- **Developer:** Rayen Al Amine
- **Client:** Abdelkader Maatallah

## Repository Structure

- `web/` — React + TypeScript + Vite + Material UI web application (Super Admin & Restaurant Admin portals)
- `firebase.json` — Firebase Hosting and Firestore configuration
- `firestore.rules` — Cloud Firestore security rules

## Setup

*(Full setup, architecture, and deployment instructions will be completed in Stage 6.)*

### Verify Firebase Configuration

From `web/`, after copying `.env.example` to `.env` and filling in your Firebase config, run:

```bash
npm run verify:firebase
```

This checks that all `VITE_FIREBASE_*` variables are set, Email/Password Auth is enabled, and Cloud Firestore exists and is locked by security rules.

