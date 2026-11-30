# WAKELNI — DEPLOYMENT AND ROLLBACK GUIDE

**Firebase Project:** `wakelni-c6fbd`  
**Production Hosting URL:** `https://wakelni-c6fbd.web.app`  
**Git Repository:** `https://github.com/Rayenalamine/WAKELNI.git` (`master`)

---

## 1. What Was Deployed in This Mission

Deployed safely on the Spark plan with zero billing changes:
- **Firebase Hosting (`wakelni-c6fbd.web.app`):** Built `web/dist` (`tsc -b && vite build`) and deployed via `firebase deploy --only hosting,firestore:rules --project wakelni-c6fbd`.
- **Firestore Security Rules (`firestore.rules`):** Compiled and released to `cloud.firestore` on `wakelni-c6fbd`.

Verified HTTP 200 responses after deployment:
- `https://wakelni-c6fbd.web.app` -> `200`
- `https://wakelni-c6fbd.web.app/apply` -> `200`
- `https://wakelni-c6fbd.web.app/admin` -> `200`

Not deployed (see [WAKELNI-REMAINING-BLOCKERS.md](WAKELNI-REMAINING-BLOCKERS.md)):
- `storage.rules` (Firebase Storage bucket not yet initialized on `wakelni-c6fbd`).
- `functions/` (Requires Blaze billing approval).

---

## 2. Standard Safe Deployment Commands

```powershell
# 1. Verify tests before deploying
Set-Location "C:\Users\DELL\Documents\wakelni\web"
npm run lint
npm run build
node --test scripts/marketplace-logic.test.mjs
npm run test:rules
npm run test:e2e

# 2. Deploy Hosting + Firestore rules
Set-Location "C:\Users\DELL\Documents\wakelni"
firebase use wakelni-c6fbd
firebase deploy --only hosting,firestore:rules --project wakelni-c6fbd
```

After Storage is initialized in Firebase Console:
```powershell
firebase deploy --only storage --project wakelni-c6fbd
```

After Blaze billing is approved:
```powershell
Set-Location "C:\Users\DELL\Documents\wakelni\functions"
npm run build
npm test
Set-Location "C:\Users\DELL\Documents\wakelni"
firebase deploy --only functions --project wakelni-c6fbd
```

---

## 3. Rollback Procedure

### Web Hosting Rollback
1. Open Firebase Console -> **Hosting** -> **Release history** for `wakelni-c6fbd`, select the previous known-good release, and click **Rollback**.
2. Or check out the previous Git commit locally, rebuild `web/`, and redeploy:
```powershell
git checkout <previous-commit-sha>
Set-Location web; npm run build
Set-Location ..; firebase deploy --only hosting --project wakelni-c6fbd
```

### Firestore Rules Rollback
1. Open Firebase Console -> **Firestore Database** -> **Rules** -> **Version history** and restore the previous ruleset, OR:
```powershell
git checkout <previous-commit-sha> -- firestore.rules
firebase deploy --only firestore:rules --project wakelni-c6fbd
```

