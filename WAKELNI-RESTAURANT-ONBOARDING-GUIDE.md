# WAKELNI — RESTAURANT ONBOARDING & PARTNER GUIDE

## 1. Self-Service Application Workflow (`/apply`)
1. Restaurant owner opens `https://wakelni-c6fbd.web.app/apply` (linked from `/login`).
2. Signs in or creates an applicant account.
3. Enters restaurant name, owner/contact name, phone, cuisine category, and street address.
4. Pins the exact restaurant location on the interactive MapLibre map.
5. Uploads logo, cover photo, and business verification document (saved via Firebase Storage under `applications/{applicantUid}/...` with `<= 5 MB` image / `<= 8 MB` PDF validation).
6. Reviews and accepts the commercial terms and proposed commission rate.
7. Saves as `DRAFT` or submits (`SUBMITTED`), and tracks status updates (`UNDER_REVIEW`, `NEEDS_INFORMATION`, `APPROVED`, `REJECTED`, `SUSPENDED`).

## 2. Super Admin Verification & Activation (`/admin/applications`)
1. Super Admin reviews the application, verifies contact/ownership and documents, and sets the agreed commission rate.
2. Approving creates a `restaurants/{id}` record linked via `applicationId`, and Super Admin provisions the restaurant's `RESTAURANT_ADMIN` account in `/admin/restaurants`.
3. Only `APPROVED` and `active == true` restaurants are visible to customers.

## 3. Djerba Prospecting Leads (`restaurantLeads`)
- 20 real Djerba businesses are stored in `restaurantLeads` (`status: PROSPECT`, `isPartner: false`, `orderingEnabled: false`, `ownerVerified: false`, `commissionRate: null`, `menu: []`).
- Visible **only** to `SUPER_ADMIN` in `/admin/applications` -> **Djerba Prospect Leads**.
- Leads are never published as active partners or enabled for ordering until the owner consents, applies, and is approved.

