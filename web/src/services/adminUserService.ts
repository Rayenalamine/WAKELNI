import { deleteApp, initializeApp } from 'firebase/app';
import { createUserWithEmailAndPassword, deleteUser, getAuth, signOut } from 'firebase/auth';
import {
  collection,
  doc,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import { db, firebaseConfig } from '../config/firebase';
import type { UserProfile } from '../types/models';

export interface CreateRestaurantAdminInput {
  restaurantId: string;
  name: string;
  email: string;
  phone: string;
  password: string;
}

/**
 * Subscribes to all users with role COURIER in real time.
 */
export function subscribeToCouriers(
  onData: (couriers: UserProfile[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'users'), where('role', '==', 'COURIER'));
  return onSnapshot(
    q,
    (snapshot) => {
      const items: UserProfile[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<UserProfile, 'id'>),
      }));
      onData(items);
    },
    (err) => onError(err),
  );
}

/**
 * Subscribes to all RESTAURANT_ADMIN users linked to a specific restaurant.
 */
export function subscribeToRestaurantAdmins(
  restaurantId: string,
  onData: (admins: UserProfile[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  const q = query(
    collection(db, 'users'),
    where('role', '==', 'RESTAURANT_ADMIN'),
    where('restaurantId', '==', restaurantId),
  );
  return onSnapshot(
    q,
    (snapshot) => {
      const items: UserProfile[] = snapshot.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<UserProfile, 'id'>),
      }));
      onData(items);
    },
    (err) => onError(err),
  );
}

/**
 * Suspends or reactivates a user (used for couriers in FR-13).
 */
export async function setUserSuspended(uid: string, suspended: boolean): Promise<void> {
  await updateDoc(doc(db, 'users', uid), { suspended });
}

/**
 * Creates a RESTAURANT_ADMIN account using a secondary Firebase app instance
 * so the currently signed-in SUPER_ADMIN stays signed in.
 * Rolls back the Auth user if the Firestore write fails.
 */
export async function createRestaurantAdminAccount(
  input: CreateRestaurantAdminInput,
): Promise<string> {
  const secondaryAppName = `secondary-admin-${Date.now()}`;
  const secondaryApp = initializeApp(firebaseConfig, secondaryAppName);
  const secondaryAuth = getAuth(secondaryApp);

  let createdUserUid: string | null = null;

  try {
    const credential = await createUserWithEmailAndPassword(
      secondaryAuth,
      input.email.trim(),
      input.password,
    );
    createdUserUid = credential.user.uid;

    try {
      // Write users/{newUid} using the MAIN app (super admin session)
      await setDoc(doc(db, 'users', createdUserUid), {
        name: input.name.trim(),
        email: input.email.trim(),
        phone: input.phone.trim(),
        role: 'RESTAURANT_ADMIN',
        restaurantId: input.restaurantId,
        language: 'en',
        suspended: false,
        createdAt: serverTimestamp(),
      });
    } catch (firestoreError) {
      // Roll back the Auth user via the secondary session if Firestore fails
      await deleteUser(credential.user);
      throw firestoreError;
    }

    return createdUserUid;
  } finally {
    await signOut(secondaryAuth).catch(() => undefined);
    await deleteApp(secondaryApp).catch(() => undefined);
  }
}

