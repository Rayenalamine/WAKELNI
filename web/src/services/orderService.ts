import {
  Timestamp,
  arrayUnion,
  collection,
  doc,
  onSnapshot,
  query,
  serverTimestamp,
  updateDoc,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../config/firebase';
import type { Order, OrderStatus } from '../types/models';

/**
 * Allowed order status transitions for a RESTAURANT_ADMIN.
 * Enforced both here in the service and in firestore.rules.
 */
const ALLOWED_RESTAURANT_TRANSITIONS: Partial<Record<OrderStatus, OrderStatus[]>> = {
  PLACED: ['ACCEPTED', 'REJECTED'],
  ACCEPTED: ['PREPARING'],
  PREPARING: ['READY'],
};

/**
 * Subscribes to all orders for a single restaurant without orderBy()
 * so no composite Firestore index is required. Sorting is done client-side.
 */
export function subscribeToRestaurantOrders(
  restaurantId: string,
  onData: (orders: Order[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'orders'), where('restaurantId', '==', restaurantId));
  return onSnapshot(
    q,
    (snapshot) => {
      const items: Order[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<Order, 'id'>),
      }));

      // Sort newest first client-side
      items.sort((a, b) => {
        const aMs = a.createdAt?.toMillis?.() ?? 0;
        const bMs = b.createdAt?.toMillis?.() ?? 0;
        return bMs - aMs;
      });

      onData(items);
    },
    (err) => onError(err),
  );
}

/**
 * Transitions an order to nextStatus if allowed by ALLOWED_RESTAURANT_TRANSITIONS.
 * Updates status, sets updatedAt to serverTimestamp(), and appends to statusHistory.
 *
 * Note: Firestore does not allow serverTimestamp() inside arrayUnion(), so
 * Timestamp.now() is used for the statusHistory entry timestamp.
 */
export async function transitionOrder(
  orderId: string,
  currentStatus: OrderStatus,
  nextStatus: OrderStatus,
  actorUid: string,
  extra?: { rejectionReason?: string; prepTimeMinutes?: number },
): Promise<void> {
  const allowed = ALLOWED_RESTAURANT_TRANSITIONS[currentStatus] ?? [];
  if (!allowed.includes(nextStatus)) {
    throw new Error(`Transition from ${currentStatus} to ${nextStatus} is not allowed.`);
  }

  const payload: Record<string, unknown> = {
    status: nextStatus,
    updatedAt: serverTimestamp(),
    statusHistory: arrayUnion({
      status: nextStatus,
      at: Timestamp.now(),
      by: actorUid,
    }),
  };
  if (nextStatus === 'REJECTED' && extra?.rejectionReason?.trim()) {
    payload.rejectionReason = extra.rejectionReason.trim();
  }
  if (nextStatus === 'ACCEPTED' && typeof extra?.prepTimeMinutes === 'number') {
    payload.prepTimeMinutes = Math.max(5, Math.min(180, Math.round(extra.prepTimeMinutes)));
  }

  await updateDoc(doc(db, 'orders', orderId), payload);
}

