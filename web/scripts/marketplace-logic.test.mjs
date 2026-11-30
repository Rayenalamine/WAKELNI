import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

function roundTnd(value) {
  return Math.round((Number.isFinite(value) ? value : 0) * 1000) / 1000;
}

function calculateCommission(subtotal, rate, serviceFee = 0) {
  const restaurantCommission = roundTnd(subtotal * rate);
  const restaurantNet = roundTnd(subtotal - restaurantCommission);
  const wakelniGrossRevenue = roundTnd(restaurantCommission + serviceFee);
  return { restaurantCommission, restaurantNet, wakelniGrossRevenue };
}

function haversineKm(a, b) {
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 2 * 6371 * Math.asin(Math.sqrt(h));
}

describe('Wakelni Marketplace Commission, Zones & Pricing', () => {
  it('calculates deterministic 15% commission and restaurant net in TND', () => {
    const res = calculateCommission(46.5, 0.15, 1.0);
    assert.equal(res.restaurantCommission, 6.975);
    assert.equal(res.restaurantNet, 39.525);
    assert.equal(res.wakelniGrossRevenue, 7.975);
  });

  it('validates Djerba service-area distance bounds', () => {
    const houmtSouk = { lat: 33.8758, lng: 10.8575 };
    const midoun = { lat: 33.8081, lng: 10.9923 };
    const tozeur = { lat: 33.91775, lng: 8.12738 };

    const djerbaDist = haversineKm(houmtSouk, midoun);
    assert.ok(djerbaDist < 20, `Expected < 20km, got ${djerbaDist}`);

    const outsideDist = haversineKm(houmtSouk, tozeur);
    assert.ok(outsideDist > 200, `Expected > 200km, got ${outsideDist}`);
  });
});

