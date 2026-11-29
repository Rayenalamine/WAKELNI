import {
  collection,
  limit,
  onSnapshot,
  orderBy,
  query,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../config/firebase';
import type { Order } from '../types/models';

/**
 * Subscribes to the latest 200 orders ordered by createdAt descending.
 * Filtering by status and restaurantId is done client-side to avoid composite indexes.
 */
export function subscribeToAllOrders(
  onData: (orders: Order[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'orders'), orderBy('createdAt', 'desc'), limit(200));
  return onSnapshot(
    q,
    (snapshot) => {
      const items: Order[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<Order, 'id'>),
      }));
      onData(items);
    },
    (err) => onError(err),
  );
}

