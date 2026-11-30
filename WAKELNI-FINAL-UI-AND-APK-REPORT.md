# WAKELNI — FINAL UI POLISH, SIGNED APKs & DEVICE REPORT

**Date:** 2026-12-01  
**Repository:** `https://github.com/Rayenalamine/WAKELNI.git` (`master`)  
**Firebase Project:** `wakelni-c6fbd`  
**Production Hosting:** `https://wakelni-c6fbd.web.app`

---

## 1. Modern Design Changes Completed

- **Customer Android (`android-client`):**
  - [Theme.kt](android-client/app/src/main/java/tn/wakelni/client/ui/theme/Theme.kt): Completed Material 3 typography hierarchy (`headlineLarge` through `labelSmall`) with refined line heights and letter-spacing.
  - [RestaurantsScreen.kt](android-client/app/src/main/java/tn/wakelni/client/ui/screens/RestaurantsScreen.kt): Added full-width Djerba Marketplace Hero Banner (`Wakelni · Djerba Delivery`) and elevated restaurant cards (`defaultElevation = 2.dp`) while preserving search, cuisine/open/favorites/recents filters, and sort.
- **Courier Android (`android-courier`):**
  - [Theme.kt](android-courier/app/src/main/java/tn/wakelni/courier/ui/theme/Theme.kt): Applied matching typography hierarchy and card shape consistency.
- **Web Portals (`web/` — Super Admin, Restaurant Admin, Partner Onboarding):**
  - [theme.ts](web/src/theme/theme.ts): Added subtle translucent frosted `MuiAppBar` (`backdropFilter: blur(12px)` in light/dark modes) and hover elevation on `MuiCard`.
  - [AppShell.tsx](web/src/components/AppShell.tsx): Polished sidebar navigation active-state pill styling.
  - Fixed all TypeScript strict errors in [InteractiveMap.tsx](web/src/components/InteractiveMap.tsx), [storageService.ts](web/src/services/storageService.ts), [models.ts](web/src/types/models.ts), [DeliverySettingsPage.tsx](web/src/pages/admin/DeliverySettingsPage.tsx), [AdminApplicationsPage.tsx](web/src/pages/admin/AdminApplicationsPage.tsx), [PartnerApplyPage.tsx](web/src/pages/PartnerApplyPage.tsx), [RestaurantFinancesPage.tsx](web/src/pages/restaurant/RestaurantFinancesPage.tsx), [RestaurantOrdersPage.tsx](web/src/pages/restaurant/RestaurantOrdersPage.tsx), and [RestaurantProfilePage.tsx](web/src/pages/restaurant/RestaurantProfilePage.tsx). Deployed updated `web/dist` to `https://wakelni-c6fbd.web.app`.

---

## 2. Signed Release APKs & Keystore Location

**Keystore Location (Outside Git — Never Committed):**
- Keystore: `C:\Users\DELL\.wakelni-signing\wakelni-release.jks` (`RSA 2048`, alias `wakelni-release`, validity `10,000` days)
- Signing properties: `C:\Users\DELL\.wakelni-signing\signing.properties`

**Signed Release APKs (`assembleRelease`):**
- **Customer APK:** `C:\Users\DELL\Documents\wakelni\android-client\app\build\outputs\apk\release\app-release.apk` (`17,134,516` bytes) — **SIGNED**
- **Courier APK:** `C:\Users\DELL\Documents\wakelni\android-courier\app\build\outputs\apk\release\app-release.apk` (`16,571,702` bytes) — **SIGNED**

---

## 3. Physical Device (`RF8M32MMTFV` / Samsung `SM-G970F`, Android 12) Status

- `adb devices -l` confirmed `RF8M32MMTFV` (`SM_G970F`) connected and authorized (`device`).
- Both `package:tn.wakelni.client` and `package:tn.wakelni.courier` are installed on the phone and launched cleanly via `adb shell am start -W`:
  - `tn.wakelni.client/.MainActivity` -> `Status: ok`, `WaitTime: 3299 ms`, `Complete`
  - `tn.wakelni.courier/.MainActivity` -> `Status: ok`, `WaitTime: 3030 ms`, `Complete`
- **APK Update Note:** `adb install -r` of the new release-signed `app-release.apk` timed out after `35s` on USB transfer / Samsung USB install verification, and switching from an existing debug-signed install to a release-signed APK requires uninstalling the older debug build first (which was not done automatically in order to preserve existing app data).
  To install the new signed release APKs on `SM-G970F`:
  1. Uninstall the older debug builds on the phone (or run `adb uninstall tn.wakelni.client` and `adb uninstall tn.wakelni.courier`).
  2. Unlock the phone screen and run:
     - `adb -s RF8M32MMTFV install "C:\Users\DELL\Documents\wakelni\android-client\app\build\outputs\apk\release\app-release.apk"`
     - `adb -s RF8M32MMTFV install "C:\Users\DELL\Documents\wakelni\android-courier\app\build\outputs\apk\release\app-release.apk"`
  3. Tap **Allow / Install** if Samsung Play Protect / Install via USB prompts on the screen.

---

## 4. Tests & Build Results

- **Web Lint (`npm run lint`):** `0` errors (`9` warnings).
- **Web Production Build (`npm run build`):** `tsc -b && vite build` exited `0` (`dist/assets/index-MCqHKHgL.js` built in `12.34s`).
- **Marketplace Unit Tests (`node --test scripts/marketplace-logic.test.mjs`):** **2/2 PASS**.
- **Firestore Rules Emulator (`npm run test:rules`):** **9/9 PASS**.
- **Cloud Functions (`functions/` `npm test`):** **8/8 PASS**.
- **Android Client (`.\gradlew.bat test assembleDebug assembleRelease`):** `BUILD SUCCESSFUL` (exit `0`).
- **Android Courier (`.\gradlew.bat test assembleDebug assembleRelease`):** `BUILD SUCCESSFUL` (exit `0`).
- **Firebase Hosting Deploy (`firebase deploy --only hosting --project wakelni-c6fbd`):** `+ Deploy complete!` (`https://wakelni-c6fbd.web.app`).

