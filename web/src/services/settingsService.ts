import { doc, getDoc, setDoc } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { DeliverySettings } from '../types/models';

const DELIVERY_SETTINGS_REF = doc(db, 'settings', 'delivery');

/**
 * Reads settings/delivery from Firestore. Returns null if not yet configured.
 */
export async function getDeliverySettings(): Promise<DeliverySettings | null> {
  const snapshot = await getDoc(DELIVERY_SETTINGS_REF);
  if (!snapshot.exists()) {
    return null;
  }
  return snapshot.data() as DeliverySettings;
}

/**
 * Saves delivery fee settings to settings/delivery. Currency is fixed to TND.
 */
export async function saveDeliverySettings(baseFee: number, pricePerKm: number): Promise<void> {
  await setDoc(DELIVERY_SETTINGS_REF, {
    baseFee,
    pricePerKm,
    currency: 'TND',
  });
}

/**
 * Calculates delivery fee rounded to the nearest 0.100 TND.
 */
export function calculateDeliveryFee(baseFee: number, pricePerKm: number, distanceKm: number): number {
  const raw = baseFee + pricePerKm * distanceKm;
  return Math.round(raw * 10) / 10;
}

