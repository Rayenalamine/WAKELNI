export interface GeoPoint {
  lat: number;
  lng: number;
}

export function roundTnd(value: number): number {
  return Math.round((Number.isFinite(value) ? value : 0) * 1000) / 1000;
}

export function haversineKm(a: GeoPoint, b: GeoPoint): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 2 * 6371 * Math.asin(Math.sqrt(h));
}

export function isInsideDjerbaServiceArea(point: GeoPoint): boolean {
  if (!Number.isFinite(point.lat) || !Number.isFinite(point.lng)) return false;
  return haversineKm(point, { lat: 33.8076, lng: 10.8451 }) <= 25;
}

export function calculatePromotionDiscount(params: {
  subtotal: number;
  discountType: string;
  discountValue: number;
  minOrderAmount?: number;
  maxDiscount?: number;
}): number {
  const { subtotal, discountType, discountValue, minOrderAmount = 0, maxDiscount } = params;
  if (subtotal < minOrderAmount || discountValue <= 0) return 0;
  const raw = discountType === 'FIXED' ? discountValue : subtotal * (discountValue / 100);
  const capped = maxDiscount && maxDiscount > 0 ? Math.min(raw, maxDiscount) : raw;
  return roundTnd(Math.max(0, Math.min(capped, subtotal)));
}

export function calculateOrderFinancials(params: {
  subtotal: number;
  deliveryFee: number;
  serviceFee: number;
  discountAmount: number;
  distanceKm: number;
  commissionRate: number;
  courierBasePayout?: number;
  courierPerKmPayout?: number;
}) {
  const subtotal = roundTnd(params.subtotal);
  const deliveryFee = roundTnd(params.deliveryFee);
  const serviceFee = roundTnd(params.serviceFee);
  const discountAmount = roundTnd(Math.min(Math.max(0, params.discountAmount), subtotal));
  const customerTotal = roundTnd(Math.max(0, subtotal + deliveryFee + serviceFee - discountAmount));
  const restaurantCommission = roundTnd(subtotal * params.commissionRate);
  const restaurantNet = roundTnd(subtotal - restaurantCommission);
  const courierPayout =
    typeof params.courierBasePayout === 'number'
      ? roundTnd(params.courierBasePayout + params.distanceKm * (params.courierPerKmPayout ?? 0))
      : deliveryFee;
  const wakelniGrossRevenue = roundTnd(
    restaurantCommission + serviceFee + deliveryFee - courierPayout - discountAmount,
  );
  return {
    subtotal,
    deliveryFee,
    serviceFee,
    discountAmount,
    customerTotal,
    restaurantCommission,
    restaurantNet,
    courierPayout,
    wakelniGrossRevenue,
  };
}

