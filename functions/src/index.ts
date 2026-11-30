import { initializeApp } from 'firebase-admin/app';
import { FieldValue, Timestamp, getFirestore } from 'firebase-admin/firestore';
import { getMessaging } from 'firebase-admin/messaging';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import {
  calculateOrderFinancials,
  calculatePromotionDiscount,
  haversineKm,
  isInsideDjerbaServiceArea,
  roundTnd,
} from './pricing.js';

initializeApp();
const db = getFirestore();

/**
 * Payment adapter interface prepared for future Tunisian gateways (D17 / Konnect / Flouci).
 * Only CASH (COD) is enabled in v1.
 */
export interface PaymentProviderAdapter {
  readonly method: string;
  authorize(amountTnd: number, orderId: string): Promise<{ status: 'PENDING' | 'AUTHORIZED' }>;
}

export class CashOnDeliveryAdapter implements PaymentProviderAdapter {
  readonly method = 'CASH';
  async authorize(): Promise<{ status: 'PENDING' }> {
    return { status: 'PENDING' };
  }
}

/**
 * Trusted server-side order creation with authoritative menu prices, availability checks,
 * promo validation, service-area check, fee calculation, and idempotency protection.
 */
export const createOrder = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError('unauthenticated', 'Authentication required.');

  const { restaurantId, items, deliveryAddress, promoCode, idempotencyKey } = request.data as {
    restaurantId: string;
    items: Array<{ menuItemId: string; quantity: number; specialInstructions?: string }>;
    deliveryAddress: {
      label: string;
      street: string;
      city: string;
      apartment?: string;
      floor?: string;
      instructions?: string;
      location: { lat: number; lng: number };
    };
    promoCode?: string;
    idempotencyKey?: string;
  };

  if (!restaurantId || !Array.isArray(items) || items.length === 0) {
    throw new HttpsError('invalid-argument', 'Restaurant and non-empty items are required.');
  }
  if (!deliveryAddress?.location || !isInsideDjerbaServiceArea(deliveryAddress.location)) {
    throw new HttpsError('failed-precondition', 'Delivery address is outside the Djerba service area.');
  }

  if (idempotencyKey) {
    const existing = await db
      .collection('orders')
      .where('clientId', '==', uid)
      .where('idempotencyKey', '==', idempotencyKey)
      .limit(1)
      .get();
    if (!existing.empty) {
      return { orderId: existing.docs[0].id, deduplicated: true };
    }
  }

  const [userSnap, restSnap, settingsSnap] = await Promise.all([
    db.collection('users').doc(uid).get(),
    db.collection('restaurants').doc(restaurantId).get(),
    db.collection('settings').doc('delivery').get(),
  ]);

  const user = userSnap.data();
  if (!user || user.role !== 'CLIENT' || user.suspended) {
    throw new HttpsError('permission-denied', 'Active CLIENT profile required.');
  }

  const rest = restSnap.data();
  if (!rest || !rest.active || rest.isTemporarilyClosed) {
    throw new HttpsError('failed-precondition', 'Restaurant is currently unavailable.');
  }

  let subtotal = 0;
  const resolvedItems = [];
  for (const line of items) {
    if (!Number.isInteger(line.quantity) || line.quantity <= 0 || line.quantity > 50) {
      throw new HttpsError('invalid-argument', 'Invalid item quantity.');
    }
    const itemSnap = await db
      .collection('restaurants')
      .doc(restaurantId)
      .collection('menuItems')
      .doc(line.menuItemId)
      .get();
    const menuData = itemSnap.data();
    if (!menuData || !menuData.available) {
      throw new HttpsError('failed-precondition', `Menu item ${line.menuItemId} unavailable.`);
    }
    const unitPrice = roundTnd(Number(menuData.price));
    subtotal = roundTnd(subtotal + unitPrice * line.quantity);
    resolvedItems.push({
      menuItemId: line.menuItemId,
      nameSnapshot: String(menuData.name),
      priceSnapshot: unitPrice,
      quantity: line.quantity,
      ...(line.specialInstructions ? { specialInstructions: line.specialInstructions } : {}),
    });
  }

  const minOrderAmount = Number(rest.minOrderAmount ?? 0);
  if (minOrderAmount > 0 && subtotal < minOrderAmount) {
    throw new HttpsError('failed-precondition', `Minimum order of ${minOrderAmount} TND required.`);
  }

  let discountAmount = 0;
  let appliedPromoCode: string | null = null;
  if (promoCode && promoCode.trim()) {
    const promoSnap = await db
      .collection('promotions')
      .where('code', '==', promoCode.trim().toUpperCase())
      .where('active', '==', true)
      .limit(5)
      .get();
    const promoDoc = promoSnap.docs
      .map((d) => d.data())
      .find((p) => !p.restaurantId || p.restaurantId === restaurantId);
    if (promoDoc) {
      discountAmount = calculatePromotionDiscount({
        subtotal,
        discountType: String(promoDoc.discountType ?? 'PERCENT'),
        discountValue: Number(promoDoc.discountValue ?? 0),
        minOrderAmount: Number(promoDoc.minOrderAmount ?? 0),
        maxDiscount: promoDoc.maxDiscount ? Number(promoDoc.maxDiscount) : undefined,
      });
      if (discountAmount > 0) {
        appliedPromoCode = String(promoDoc.code);
      }
    }
  }

  const settings = settingsSnap.data() ?? { baseFee: 2, pricePerKm: 0.7 };
  const distanceKm = roundTnd(haversineKm(rest.location, deliveryAddress.location));
  const deliveryFee = roundTnd(Number(settings.baseFee ?? 0) + distanceKm * Number(settings.pricePerKm ?? 0));
  const serviceFee = roundTnd(subtotal * Number(settings.serviceFeeRate ?? 0));
  const total = roundTnd(Math.max(0, subtotal + deliveryFee + serviceFee - discountAmount));

  const paymentAdapter = new CashOnDeliveryAdapter();
  const paymentAuth = await paymentAdapter.authorize();

  const orderRef = await db.collection('orders').add({
    clientId: uid,
    clientName: String(user.name ?? ''),
    clientPhone: String(user.phone ?? ''),
    restaurantId,
    courierId: null,
    items: resolvedItems,
    subtotal,
    deliveryFee,
    serviceFee,
    discountAmount,
    ...(appliedPromoCode ? { promoCode: appliedPromoCode } : {}),
    distanceKm,
    total,
    deliveryAddress,
    paymentMethod: paymentAdapter.method,
    paymentStatus: paymentAuth.status,
    status: 'PLACED',
    statusHistory: [{ status: 'PLACED', at: Timestamp.now(), by: uid }],
    ...(idempotencyKey ? { idempotencyKey } : {}),
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  return { orderId: orderRef.id, total };
});

/**
 * Atomic courier claim preventing two couriers from claiming the same READY order.
 */
export const claimDelivery = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError('unauthenticated', 'Authentication required.');
  const { orderId } = request.data as { orderId: string };
  if (!orderId) throw new HttpsError('invalid-argument', 'orderId required.');

  const courierSnap = await db.collection('users').doc(uid).get();
  const courier = courierSnap.data();
  if (!courier || courier.role !== 'COURIER' || courier.suspended || !courier.isAvailable) {
    throw new HttpsError('permission-denied', 'Active online courier required.');
  }

  const orderRef = db.collection('orders').doc(orderId);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(orderRef);
    const data = snap.data();
    if (!data) throw new HttpsError('not-found', 'Order not found.');
    if (data.status !== 'READY' || data.courierId !== null) {
      throw new HttpsError('failed-precondition', 'Order already claimed or not ready.');
    }
    tx.update(orderRef, { courierId: uid, updatedAt: FieldValue.serverTimestamp() });
  });

  return { orderId, courierId: uid };
});

/**
 * Completes delivery and records a deterministic financialLedger entry atomically.
 */
export const completeDelivery = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError('unauthenticated', 'Authentication required.');
  const { orderId } = request.data as { orderId: string };
  if (!orderId) throw new HttpsError('invalid-argument', 'orderId required.');

  const orderRef = db.collection('orders').doc(orderId);
  await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    const order = orderSnap.data();
    if (!order) throw new HttpsError('not-found', 'Order not found.');
    if (order.courierId !== uid || order.status !== 'PICKED_UP') {
      throw new HttpsError('failed-precondition', 'Only assigned courier can complete PICKED_UP order.');
    }
    const [restSnap, settingsSnap] = await Promise.all([
      tx.get(db.collection('restaurants').doc(order.restaurantId)),
      tx.get(db.collection('settings').doc('delivery')),
    ]);
    const commissionRate = Number(restSnap.data()?.commissionRate ?? 0.15);
    const settings = settingsSnap.data() ?? {};
    const fin = calculateOrderFinancials({
      subtotal: Number(order.subtotal ?? 0),
      deliveryFee: Number(order.deliveryFee ?? 0),
      serviceFee: Number(order.serviceFee ?? 0),
      discountAmount: Number(order.discountAmount ?? 0),
      distanceKm: Number(order.distanceKm ?? 0),
      commissionRate,
      courierBasePayout:
        typeof settings.courierBasePayout === 'number' ? settings.courierBasePayout : undefined,
      courierPerKmPayout:
        typeof settings.courierPerKmPayout === 'number' ? settings.courierPerKmPayout : undefined,
    });

    tx.update(orderRef, {
      status: 'DELIVERED',
      updatedAt: FieldValue.serverTimestamp(),
      statusHistory: FieldValue.arrayUnion({
        status: 'DELIVERED',
        at: Timestamp.now(),
        by: uid,
      }),
    });

    tx.set(db.collection('financialLedger').doc(orderId), {
      orderId,
      restaurantId: order.restaurantId,
      courierId: uid,
      subtotal: fin.subtotal,
      deliveryFee: fin.deliveryFee,
      serviceFee: fin.serviceFee,
      discountAmount: fin.discountAmount,
      customerTotal: Number(order.total ?? fin.customerTotal),
      commissionRate,
      restaurantCommission: fin.restaurantCommission,
      restaurantNet: fin.restaurantNet,
      courierPayout: fin.courierPayout,
      wakelniGrossRevenue: fin.wakelniGrossRevenue,
      reconciliationStatus: 'PENDING_COD',
      createdAt: FieldValue.serverTimestamp(),
    });
  });

  return { orderId, status: 'DELIVERED' };
});

/**
 * Trusted FCM notification dispatcher on order status changes (requires Blaze plan to deploy).
 */
export const sendOrderNotification = onDocumentWritten('orders/{orderId}', async (event) => {
  const after = event.data?.after.data();
  const before = event.data?.before.data();
  if (!after || after.status === before?.status) return;

  const orderId = event.params.orderId;
  const messaging = getMessaging();

  const clientSnap = await db.collection('users').doc(after.clientId).get();
  const clientToken = clientSnap.data()?.fcmToken as string | undefined;
  if (clientToken) {
    await messaging
      .send({
        token: clientToken,
        data: { orderId, status: String(after.status) },
        notification: {
          title: 'Wakelni Order Update',
          body: `Order #${orderId.slice(0, 8)} is now ${after.status}`,
        },
      })
      .catch(async (err) => {
        if (String(err?.code).includes('registration-token-not-registered')) {
          await db.collection('users').doc(after.clientId).update({ fcmToken: FieldValue.delete() });
        }
      });
  }
});

