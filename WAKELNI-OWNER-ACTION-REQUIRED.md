# WAKELNI — OWNER ACTION REQUIRED

Only actions that genuinely require owner credentials, billing approval, legal permissions, or physical testing in Djerba are listed below:

1. **Deploy Updated Security Rules & Web Hosting (`wakelni-c6fbd`):**
   - Run in `C:\Users\DELL\Documents\wakelni\web`: `npm run build`
   - Run in `C:\Users\DELL\Documents\wakelni`: `firebase deploy --only hosting,firestore:rules,storage`
2. **Firebase Blaze Plan Approval (Required for Cloud Functions & Killed-App FCM):**
   - `functions/` (`createOrder`, `claimDelivery`, `completeDelivery`, `sendOrderNotification`) is built and unit-tested locally, but Cloud Functions v2 cannot be deployed on the free Spark plan.
   - Once you approve Blaze billing on `wakelni-c6fbd`, deploy with `firebase deploy --only functions`.
3. **Commercial Mapbox API Key (Optional, for Geocoding & Road-Following Routing):**
   - Create a Mapbox account and generate an access token.
   - Configure `VITE_MAPBOX_ACCESS_TOKEN` in `web/.env.local` (never commit) and `MAPBOX_ACCESS_TOKEN` in `android-client/local.properties` and `android-courier/local.properties` (never commit).
   - Without this key, interactive MapLibre GL JS + OpenFreeMap tiles work, while geocoding/routing APIs remain explicitly unconfigured.
4. **Djerba Restaurant Partner Consent & Legal Photography:**
   - Contact the 20 prospects in `/admin/applications` (`restaurantLeads`), obtain signed commercial agreement and commission rate, and upload owner-provided/licensed photos via Firebase Storage before activating any restaurant.
5. **Physical Djerba Field Test:**
   - Install the latest debug APKs (`android-client` and `android-courier`) on physical Android devices in Djerba and complete one end-to-end delivery journey while recording real GPS tracking.
6. **Google Play Store Signing & Release:**
   - Generate release keystores (`.jks`, outside Git) and complete Play Console store listings when ready for public distribution.

