# WAKELNI — BUSINESS MODEL & FINANCIAL LEDGER

## 1. Configurable Revenue & Fee Structure
- **Restaurant Commission:** Configurable per restaurant (example planning default: `15%` of item subtotal; always agreed with the restaurant owner during onboarding). Menu prices are never silently inflated.
- **Customer Charges:**
  - `deliveryFee = baseFee + (distanceKm * pricePerKm)` (from `settings/delivery` / zone overrides).
  - `serviceFee = subtotal * serviceFeeRate` (optional configurable rate, disclosed at checkout).
  - `smallOrderFee` (optional when `subtotal < smallOrderThreshold`).
  - `discountAmount` (disclosed promo code discount).
- **Courier Payout:** Configurable `courierBasePayout + (distanceKm * courierPerKmPayout)` plus incentives/bonuses.

## 2. Financial Ledger (`financialLedger/{orderId}`)
- Written deterministically by trusted backend (`functions/src/index.ts` -> `completeDelivery`) or reconciled by `SUPER_ADMIN`.
- Tracks: `subtotal`, `deliveryFee`, `serviceFee`, `discountAmount`, `customerTotal`, `commissionRate`, `restaurantCommission`, `restaurantNet`, `courierPayout`, `wakelniGrossRevenue`, and `reconciliationStatus` (`PENDING_COD | RECONCILED | REFUNDED`).
- Cash-on-Delivery (COD) commissions are marked `PENDING_COD` until cash settlement is reconciled.

