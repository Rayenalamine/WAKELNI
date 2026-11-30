import assert from 'node:assert/strict';
import test from 'node:test';
import {
  calculateOrderFinancials,
  calculatePromotionDiscount,
  isInsideDjerbaServiceArea,
} from '../lib/pricing.js';

test('calculatePromotionDiscount enforces minOrderAmount and maxDiscount', () => {
  assert.equal(
    calculatePromotionDiscount({
      subtotal: 10,
      discountType: 'PERCENT',
      discountValue: 20,
      minOrderAmount: 15,
    }),
    0,
  );
  assert.equal(
    calculatePromotionDiscount({
      subtotal: 50,
      discountType: 'PERCENT',
      discountValue: 20,
      minOrderAmount: 15,
      maxDiscount: 6,
    }),
    6,
  );
});

test('calculateOrderFinancials computes deterministic commission, courier payout, and Wakelni revenue', () => {
  const res = calculateOrderFinancials({
    subtotal: 40,
    deliveryFee: 3.5,
    serviceFee: 1.0,
    discountAmount: 2.0,
    distanceKm: 3.0,
    commissionRate: 0.15,
    courierBasePayout: 2.0,
    courierPerKmPayout: 0.5,
  });
  assert.equal(res.customerTotal, 42.5);
  assert.equal(res.restaurantCommission, 6);
  assert.equal(res.restaurantNet, 34);
  assert.equal(res.courierPayout, 3.5);
  assert.equal(res.wakelniGrossRevenue, 5);
});

test('isInsideDjerbaServiceArea accepts Houmt Souk and rejects Tunis', () => {
  assert.equal(isInsideDjerbaServiceArea({ lat: 33.875, lng: 10.857 }), true);
  assert.equal(isInsideDjerbaServiceArea({ lat: 36.8065, lng: 10.1815 }), false);
});

