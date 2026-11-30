import {
  addDoc,
  collection,
  doc,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  updateDoc,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../config/firebase';
import type { GeoLocation, Restaurant } from '../types/models';

export interface RestaurantInput {
  name: string;
  description: string;
  address: string;
  location: GeoLocation;
  phone: string;
  openingHours: string;
  imageUrl?: string;
}

/**
 * Subscribes to all restaurants in real time, ordered by creation date (newest first).
 */
export function subscribeToRestaurants(
  onData: (restaurants: Restaurant[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'restaurants'), orderBy('createdAt', 'desc'));
  return onSnapshot(
    q,
    (snapshot) => {
      const items: Restaurant[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<Restaurant, 'id'>),
      }));
      onData(items);
    },
    (err) => onError(err),
  );
}

/**
 * Creates a new active restaurant document.
 */
export async function createRestaurant(input: RestaurantInput): Promise<string> {
  const payload: Record<string, unknown> = {
    name: input.name.trim(),
    description: input.description.trim(),
    address: input.address.trim(),
    location: input.location,
    phone: input.phone.trim(),
    openingHours: input.openingHours.trim(),
    active: true,
    createdAt: serverTimestamp(),
  };

  if (input.imageUrl?.trim()) {
    payload.imageUrl = input.imageUrl.trim();
  }

  const ref = await addDoc(collection(db, 'restaurants'), payload);
  return ref.id;
}

/**
 * Updates an existing restaurant's editable fields.
 */
export async function updateRestaurant(id: string, input: RestaurantInput): Promise<void> {
  const payload: Record<string, unknown> = {
    name: input.name.trim(),
    description: input.description.trim(),
    address: input.address.trim(),
    location: input.location,
    phone: input.phone.trim(),
    openingHours: input.openingHours.trim(),
    imageUrl: input.imageUrl?.trim() || '',
  };

  await updateDoc(doc(db, 'restaurants', id), payload);
}

/**
 * Subscribes to a single restaurant document in real time.
 */
export function subscribeToRestaurant(
  restaurantId: string,
  onData: (restaurant: Restaurant | null) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  return onSnapshot(
    doc(db, 'restaurants', restaurantId),
    (snapshot) => {
      if (!snapshot.exists()) {
        onData(null);
        return;
      }
      onData({
        id: snapshot.id,
        ...(snapshot.data() as Omit<Restaurant, 'id'>),
      });
    },
    (err) => onError(err),
  );
}

/**
 * Updates only phone and openingHours of a restaurant (FR-26 for RESTAURANT_ADMIN).
 */
export async function updateRestaurantProfile(
  restaurantId: string,
  phone: string,
  openingHours: string,
  extras?: {
    isTemporarilyClosed?: boolean;
    prepTimeMinutes?: number;
    logoUrl?: string;
    coverUrl?: string;
    imageUrl?: string;
  },
): Promise<void> {
  const payload: Record<string, unknown> = {
    phone: phone.trim(),
    openingHours: openingHours.trim(),
  };
  if (typeof extras?.isTemporarilyClosed === 'boolean') {
    payload.isTemporarilyClosed = extras.isTemporarilyClosed;
  }
  if (typeof extras?.prepTimeMinutes === 'number' && Number.isFinite(extras.prepTimeMinutes)) {
    payload.prepTimeMinutes = Math.max(5, Math.min(180, Math.round(extras.prepTimeMinutes)));
  }
  if (extras?.logoUrl !== undefined) payload.logoUrl = extras.logoUrl;
  if (extras?.coverUrl !== undefined) payload.coverUrl = extras.coverUrl;
  if (extras?.imageUrl !== undefined) payload.imageUrl = extras.imageUrl;

  await updateDoc(doc(db, 'restaurants', restaurantId), payload);
}

/**
 * Activates or deactivates a restaurant (soft delete instead of hard delete).
 */
export async function setRestaurantActive(id: string, active: boolean): Promise<void> {
  await updateDoc(doc(db, 'restaurants', id), { active });
}

