import assert from 'node:assert/strict';
import test from 'node:test';
import {
  calculateCancellationAdjustment,
  canClaimDelivery,
  canCompleteDelivery,
  validateAndBuildOrder,
} from '../lib/orderLogic.js';

const baseValidInput = () => ({
  uid: 'client-1',
  userRole: 'CLIENT',
  userSuspended: false,
  userName: 'Amira',
  userPhone: '+21620000000',
  restaurantId: 'rest-1',
  restaurantActive: true,
  restaurantClosed: false,
  restaurantLocation: { lat: 33.8758, lng: 10.8575 },
  restaurantMinOrder: 10,
  items: [{ menuItemId: 'm1', quantity: 2 }],
  menuCatalog: {
    m1: { name: 'Brik à l’oeuf', price: 7.5, available: true },
  },
  deliveryLocation: { lat: 33.88, lng: 10.86 },
  baseFee: 2,
  pricePerKm: 0.7,
  serviceFeeRate: 0.05,
  promo: null,
});

test('validateAndBuildOrder computes authoritative subtotal, fees, promo, and total', () => {
  const res = validateAndBuildOrder({
    ...baseValidInput(),
    promo: {
      code: 'DJERBA10',
      restaurantId: 'rest-1',
      discountType: 'PERCENT',
      discountValue: 10,
      minOrderAmount: 10,
      active: true,
    },
  });
  assert.equal(res.ok, true);
  if (res.ok) {
    assert.equal(res.data.subtotal, 15);
    assert.equal(res.data.serviceFee, 0.75);
    assert.equal(res.data.discountAmount, 1.5);
    assert.equal(res.data.promoCode, 'DJERBA10');
    assert.ok(res.data.total > 14);
  }
});

test('validateAndBuildOrder rejects unauthorized roles, unavailable items, invalid qty, and out-of-zone', () => {
  assert.equal(validateAndBuildOrder({ ...baseValidInput(), userRole: 'COURIER' }).ok, false);
  assert.equal(validateAndBuildOrder({ ...baseValidInput(), userSuspended: true }).ok, false);
  assert.equal(validateAndBuildOrder({ ...baseValidInput(), items: [] }).ok, false);
  assert.equal(
    validateAndBuildOrder({ ...baseValidInput(), items: [{ menuItemId: 'm1', quantity: 0 }] }).ok,
    false,
  );
  assert.equal(
    validateAndBuildOrder({ ...baseValidInput(), items: [{ menuItemId: 'm1', quantity: 51 }] }).ok,
    false,
  );
  assert.equal(validateAndBuildOrder({ ...baseValidInput(), restaurantClosed: true }).ok, false);
  assert.equal(
    validateAndBuildOrder({
      ...baseValidInput(),
      menuCatalog: { m1: { name: 'Brik', price: 7.5, available: false } },
    }).ok,
    false,
  );
  assert.equal(
    validateAndBuildOrder({ ...baseValidInput(), deliveryLocation: { lat: 36.8, lng: 10.18 } }).ok,
    false,
  );
  assert.equal(
    validateAndBuildOrder({ ...baseValidInput(), restaurantMinOrder: 25 }).ok,
    false,
  );
});

test('canClaimDelivery prevents concurrent second courier claim and non-READY claims', () => {
  const first = canClaimDelivery({
    courierRole: 'COURIER',
    courierSuspended: false,
    courierAvailable: true,
    orderStatus: 'READY',
    orderCourierId: null,
  });
  assert.equal(first.ok, true);

  const second = canClaimDelivery({
    courierRole: 'COURIER',
    courierSuspended: false,
    courierAvailable: true,
    orderStatus: 'READY',
    orderCourierId: 'courier-1',
  });
  assert.equal(second.ok, false);

  const offline = canClaimDelivery({
    courierRole: 'COURIER',
    courierSuspended: false,
    courierAvailable: false,
    orderStatus: 'READY',
    orderCourierId: null,
  });
  assert.equal(offline.ok, false);
});

test('canCompleteDelivery rejects wrong courier or invalid order status', () => {
  assert.equal(
    canCompleteDelivery({ courierUid: 'c1', orderCourierId: 'c1', orderStatus: 'PICKED_UP' }).ok,
    true,
  );
  assert.equal(
    canCompleteDelivery({ courierUid: 'c2', orderCourierId: 'c1', orderStatus: 'PICKED_UP' }).ok,
    false,
  );
  assert.equal(
    canCompleteDelivery({ courierUid: 'c1', orderCourierId: 'c1', orderStatus: 'READY' }).ok,
    false,
  );
});

test('calculateCancellationAdjustment zeros COD and commission for cancelled/rejected COD orders', () => {
  const adj = calculateCancellationAdjustment({
    orderStatus: 'CANCELLED',
    paymentMethod: 'CASH',
    total: 22.5,
  });
  assert.equal(adj.voided, true);
  assert.equal(adj.codAmountDue, 0);
  assert.equal(adj.restaurantCommissionDue, 0);
  assert.equal(adj.courierPayoutDue, 0);
  assert.equal(adj.refundRequired, false);
});

