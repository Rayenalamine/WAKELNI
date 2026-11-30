import {
  calculateOrderFinancials,
  calculatePromotionDiscount,
  haversineKm,
  isInsideDjerbaServiceArea,
  roundTnd,
  type GeoPoint,
} from './pricing.js';

export interface OrderItemInput {
  menuItemId: string;
  quantity: number;
  specialInstructions?: string;
}

export interface MenuCatalogEntry {
  name: string;
  price: number;
  available: boolean;
}

export interface BuildOrderInput {
  uid: string;
  userRole: string;
  userSuspended: boolean;
  userName: string;
  userPhone: string;
  restaurantId: string;
  restaurantActive: boolean;
  restaurantClosed: boolean;
  restaurantLocation: GeoPoint;
  restaurantMinOrder?: number;
  items: OrderItemInput[];
  menuCatalog: Record<string, MenuCatalogEntry>;
  deliveryLocation: GeoPoint;
  baseFee: number;
  pricePerKm: number;
  serviceFeeRate?: number;
  promo?: {
    code: string;
    restaurantId?: string | null;
    discountType: string;
    discountValue: number;
    minOrderAmount?: number;
    maxDiscount?: number;
    active: boolean;
  } | null;
}

export type OrderLogicResult<T> =
  | { ok: true; data: T }
  | { ok: false; code: 'permission-denied' | 'invalid-argument' | 'failed-precondition'; message: string };

export function validateAndBuildOrder(input: BuildOrderInput): OrderLogicResult<{
  items: Array<{
    menuItemId: string;
    nameSnapshot: string;
    priceSnapshot: number;
    quantity: number;
    specialInstructions?: string;
  }>;
  subtotal: number;
  deliveryFee: number;
  serviceFee: number;
  discountAmount: number;
  promoCode?: string;
  distanceKm: number;
  total: number;
}> {
  if (input.userRole !== 'CLIENT' || input.userSuspended) {
    return { ok: false, code: 'permission-denied', message: 'Active CLIENT profile required.' };
  }
  if (!input.restaurantId || !Array.isArray(input.items) || input.items.length === 0) {
    return { ok: false, code: 'invalid-argument', message: 'Restaurant and non-empty items are required.' };
  }
  if (!isInsideDjerbaServiceArea(input.deliveryLocation)) {
    return { ok: false, code: 'failed-precondition', message: 'Delivery address is outside the Djerba service area.' };
  }
  if (!input.restaurantActive || input.restaurantClosed) {
    return { ok: false, code: 'failed-precondition', message: 'Restaurant is currently unavailable.' };
  }

  let subtotal = 0;
  const resolvedItems: Array<{
    menuItemId: string;
    nameSnapshot: string;
    priceSnapshot: number;
    quantity: number;
    specialInstructions?: string;
  }> = [];

  for (const line of input.items) {
    if (!Number.isInteger(line.quantity) || line.quantity <= 0 || line.quantity > 50) {
      return { ok: false, code: 'invalid-argument', message: 'Invalid item quantity.' };
    }
    const menuItem = input.menuCatalog[line.menuItemId];
    if (!menuItem || !menuItem.available) {
      return { ok: false, code: 'failed-precondition', message: `Menu item ${line.menuItemId} unavailable.` };
    }
    const unitPrice = roundTnd(Number(menuItem.price));
    subtotal = roundTnd(subtotal + unitPrice * line.quantity);
    resolvedItems.push({
      menuItemId: line.menuItemId,
      nameSnapshot: String(menuItem.name),
      priceSnapshot: unitPrice,
      quantity: line.quantity,
      ...(line.specialInstructions ? { specialInstructions: line.specialInstructions } : {}),
    });
  }

  const minOrder = Number(input.restaurantMinOrder ?? 0);
  if (minOrder > 0 && subtotal < minOrder) {
    return { ok: false, code: 'failed-precondition', message: `Minimum order of ${minOrder} TND required.` };
  }

  let discountAmount = 0;
  let promoCode: string | undefined;
  if (
    input.promo &&
    input.promo.active &&
    (!input.promo.restaurantId || input.promo.restaurantId === input.restaurantId)
  ) {
    discountAmount = calculatePromotionDiscount({
      subtotal,
      discountType: input.promo.discountType,
      discountValue: input.promo.discountValue,
      minOrderAmount: input.promo.minOrderAmount,
      maxDiscount: input.promo.maxDiscount,
    });
    if (discountAmount > 0) promoCode = input.promo.code;
  }

  const distanceKm = roundTnd(haversineKm(input.restaurantLocation, input.deliveryLocation));
  const deliveryFee = roundTnd(Math.max(0, input.baseFee) + distanceKm * Math.max(0, input.pricePerKm));
  const serviceFee = roundTnd(subtotal * Math.max(0, input.serviceFeeRate ?? 0));
  const total = roundTnd(Math.max(0, subtotal + deliveryFee + serviceFee - discountAmount));

  return {
    ok: true,
    data: {
      items: resolvedItems,
      subtotal,
      deliveryFee,
      serviceFee,
      discountAmount,
      ...(promoCode ? { promoCode } : {}),
      distanceKm,
      total,
    },
  };
}

export function canClaimDelivery(params: {
  courierRole: string;
  courierSuspended: boolean;
  courierAvailable: boolean;
  orderStatus: string;
  orderCourierId: string | null;
}): OrderLogicResult<true> {
  if (params.courierRole !== 'COURIER' || params.courierSuspended || !params.courierAvailable) {
    return { ok: false, code: 'permission-denied', message: 'Active online courier required.' };
  }
  if (params.orderStatus !== 'READY' || params.orderCourierId !== null) {
    return { ok: false, code: 'failed-precondition', message: 'Order already claimed or not ready.' };
  }
  return { ok: true, data: true };
}

export function canCompleteDelivery(params: {
  courierUid: string;
  orderCourierId: string | null;
  orderStatus: string;
}): OrderLogicResult<true> {
  if (params.orderCourierId !== params.courierUid || params.orderStatus !== 'PICKED_UP') {
    return {
      ok: false,
      code: 'failed-precondition',
      message: 'Only assigned courier can complete PICKED_UP order.',
    };
  }
  return { ok: true, data: true };
}

export function calculateCancellationAdjustment(params: {
  orderStatus: string;
  paymentMethod: string;
  total: number;
}) {
  const voided = params.orderStatus === 'CANCELLED' || params.orderStatus === 'REJECTED';
  return {
    voided,
    codAmountDue: voided ? 0 : roundTnd(params.total),
    restaurantCommissionDue: 0,
    courierPayoutDue: 0,
    refundRequired: !voided ? false : params.paymentMethod !== 'CASH',
  };
}

export { calculateOrderFinancials };

