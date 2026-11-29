import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  orderBy,
  query,
  updateDoc,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../config/firebase';
import type { MenuItem } from '../types/models';

export interface MenuItemInput {
  name: string;
  description: string;
  price: number;
  category: string;
  imageUrl?: string;
  available: boolean;
}

/**
 * Subscribes to all menu items of a restaurant in real time, ordered by name.
 */
export function subscribeToMenuItems(
  restaurantId: string,
  onData: (items: MenuItem[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(
    collection(db, 'restaurants', restaurantId, 'menuItems'),
    orderBy('name', 'asc'),
  );
  return onSnapshot(
    q,
    (snapshot) => {
      const items: MenuItem[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<MenuItem, 'id'>),
      }));
      onData(items);
    },
    (err) => onError(err),
  );
}

/**
 * Creates a new menu item in restaurants/{restaurantId}/menuItems.
 */
export async function createMenuItem(restaurantId: string, input: MenuItemInput): Promise<string> {
  const payload: Record<string, unknown> = {
    name: input.name.trim(),
    description: input.description.trim(),
    price: input.price,
    category: input.category.trim(),
    available: input.available,
  };
  if (input.imageUrl?.trim()) {
    payload.imageUrl = input.imageUrl.trim();
  }
  const ref = await addDoc(collection(db, 'restaurants', restaurantId, 'menuItems'), payload);
  return ref.id;
}

/**
 * Updates an existing menu item.
 */
export async function updateMenuItem(
  restaurantId: string,
  itemId: string,
  input: MenuItemInput,
): Promise<void> {
  await updateDoc(doc(db, 'restaurants', restaurantId, 'menuItems', itemId), {
    name: input.name.trim(),
    description: input.description.trim(),
    price: input.price,
    category: input.category.trim(),
    imageUrl: input.imageUrl?.trim() || '',
    available: input.available,
  });
}

/**
 * Toggles a menu item's availability (FR-21).
 */
export async function setMenuItemAvailable(
  restaurantId: string,
  itemId: string,
  available: boolean,
): Promise<void> {
  await updateDoc(doc(db, 'restaurants', restaurantId, 'menuItems', itemId), { available });
}

/**
 * Deletes a menu item (safe because past orders store nameSnapshot & priceSnapshot).
 */
export async function deleteMenuItem(restaurantId: string, itemId: string): Promise<void> {
  await deleteDoc(doc(db, 'restaurants', restaurantId, 'menuItems', itemId));
}

