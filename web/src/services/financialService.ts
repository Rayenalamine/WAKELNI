import type { DeliverySettings, FinancialLedgerEntry, Order } from '../types/models';

export interface OrderPricingBreakdown {
  subtotal: number;
  deliveryFee: number;
  serviceFee: number;
  smallOrderFee: number;
  discountAmount: number;
  taxAmount: number;
  customerTotal: number;
}

export interface CommissionAndPayoutBreakdown extends OrderPricingBreakdown {
  commissionRate: number;
  restaurantCommission: number;
  restaurantNet: number;
  courierPayout: number;
  wakelniGrossRevenue: number;
}

function roundTnd(value: number): number {
  return Math.round((Number.isFinite(value) ? value : 0) * 1000) / 1000;
}

export function calculateCustomerOrderPricing(
  subtotal: number,
  distanceKm: number,
  settings: DeliverySettings,
  discountAmount = 0,
): OrderPricingBreakdown {
  const safeSubtotal = Math.max(0, roundTnd(subtotal));
  const safeDistance = Math.max(0, Number.isFinite(distanceKm) ? distanceKm : 0);
  const deliveryFee = roundTnd(settings.baseFee + safeDistance * settings.pricePerKm);
  const serviceFee = roundTnd(safeSubtotal * (settings.serviceFeeRate ?? 0));
  const threshold = settings.smallOrderThreshold ?? 0;
  const smallOrderFee =
    threshold > 0 && safeSubtotal > 0 && safeSubtotal < threshold
      ? roundTnd(settings.smallOrderFee ?? 0)
      : 0;
  const safeDiscount = Math.min(safeSubtotal, Math.max(0, roundTnd(discountAmount)));
  const taxAmount = 0;
  const customerTotal = roundTnd(
    Math.max(0, safeSubtotal - safeDiscount + deliveryFee + serviceFee + smallOrderFee + taxAmount),
  );

  return {
    subtotal: safeSubtotal,
    deliveryFee,
    serviceFee,
    smallOrderFee,
    discountAmount: safeDiscount,
    taxAmount,
    customerTotal,
  };
}

/**
 * Deterministic server-compatible financial breakdown for a completed/settled order.
 * Commission is calculated on item subtotal (never inflated on customer menu prices).
 */
export function calculateOrderFinancials(
  order: Pick<
    Order,
    'subtotal' | 'deliveryFee' | 'serviceFee' | 'smallOrderFee' | 'discountAmount' | 'distanceKm' | 'total'
  >,
  commissionRate: number,
  settings: DeliverySettings,
): CommissionAndPayoutBreakdown {
  const safeRate = Math.min(1, Math.max(0, Number.isFinite(commissionRate) ? commissionRate : 0));
  const subtotal = roundTnd(order.subtotal);
  const deliveryFee = roundTnd(order.deliveryFee);
  const serviceFee = roundTnd(order.serviceFee ?? 0);
  const smallOrderFee = roundTnd(order.smallOrderFee ?? 0);
  const discountAmount = roundTnd(order.discountAmount ?? 0);
  const customerTotal = roundTnd(order.total);

  const restaurantCommission = roundTnd(subtotal * safeRate);
  const restaurantNet = roundTnd(Math.max(0, subtotal - restaurantCommission));
  const courierBase = settings.courierBasePayout ?? deliveryFee;
  const courierPerKm = settings.courierPerKmPayout ?? 0;
  const courierPayout = roundTnd(Math.max(0, courierBase + order.distanceKm * courierPerKm));
  const wakelniGrossRevenue = roundTnd(
    restaurantCommission + serviceFee + smallOrderFee + deliveryFee - courierPayout - discountAmount,
  );

  return {
    subtotal,
    deliveryFee,
    serviceFee,
    smallOrderFee,
    discountAmount,
    taxAmount: 0,
    customerTotal,
    commissionRate: safeRate,
    restaurantCommission,
    restaurantNet,
    courierPayout,
    wakelniGrossRevenue,
  };
}

export function summarizeLedger(entries: FinancialLedgerEntry[]) {
  return entries.reduce(
    (acc, entry) => {
      acc.totalCustomerVolume = roundTnd(acc.totalCustomerVolume + entry.customerTotal);
      acc.totalCommission = roundTnd(acc.totalCommission + entry.restaurantCommission);
      acc.totalCourierPayouts = roundTnd(acc.totalCourierPayouts + entry.courierPayout);
      acc.totalRestaurantNet = roundTnd(acc.totalRestaurantNet + entry.restaurantNet);
      if (entry.reconciliationStatus === 'RECONCILED') {
        acc.reconciledRevenue = roundTnd(acc.reconciledRevenue + entry.wakelniGrossRevenue);
      } else if (entry.reconciliationStatus === 'PENDING_COD') {
        acc.pendingCodRevenue = roundTnd(acc.pendingCodRevenue + entry.wakelniGrossRevenue);
      }
      return acc;
    },
    {
      totalCustomerVolume: 0,
      totalCommission: 0,
      totalCourierPayouts: 0,
      totalRestaurantNet: 0,
      reconciledRevenue: 0,
      pendingCodRevenue: 0,
    },
  );
}

