import { deleteApp, initializeApp } from 'firebase/app';
import {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  deleteUser,
  getAuth,
  sendPasswordResetEmail,
  signOut,
} from 'firebase/auth';
import {
  addDoc,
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
import { auth, db, firebaseConfig, isQaEmulatorMode } from '../config/firebase';
import type { Order, UserProfile } from '../types/models';

export interface CreateRestaurantAdminInput {
  restaurantId: string;
  name: string;
  email: string;
  phone: string;
  password: string;
}

export interface CreateCourierInput {
  name: string;
  email: string;
  phone: string;
  password?: string;
  sendInviteReset?: boolean;
}

export type CourierLifecycleAction = 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';

async function recordAuditLog(
  action: string,
  targetUid: string,
  details: Record<string, unknown>,
): Promise<void> {
  try {
    await addDoc(collection(db, 'auditLogs'), {
      action,
      targetUid,
      performedBy: auth.currentUser?.uid ?? 'unknown',
      performedByEmail: auth.currentUser?.email ?? '',
      details,
      createdAt: serverTimestamp(),
    });
  } catch {
    // Non-blocking: never fail primary admin action if audit log write is denied in legacy test setups.
  }
}

function initSecondaryAuth(label: string) {
  const secondaryApp = initializeApp(firebaseConfig, `${label}-${Date.now()}`);
  const secondaryAuth = getAuth(secondaryApp);
  if (isQaEmulatorMode() && typeof window !== 'undefined') {
    const host = window.location.hostname || '127.0.0.1';
    connectAuthEmulator(secondaryAuth, `http://${host}:9099`, { disableWarnings: true });
  }
  return { secondaryApp, secondaryAuth };
}

function generateTempPassword(): string {
  const bytes = new Uint8Array(12);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (b) => b.toString(36).padStart(2, '0')).join('').slice(0, 14) + '!W9';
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
 * Subscribes to all orders so Super Admin CouriersPage can compute assigned deliveries
 * and delivery history per courier.
 */
export function subscribeToAllOrdersForCouriers(
  onData: (orders: Order[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'orders'),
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
 * Creates a COURIER account using a secondary Firebase app instance
 * so the currently signed-in SUPER_ADMIN stays signed in.
 * Sets initial availability to offline (isAvailable: false) and role strictly to COURIER.
 * Rolls back the Auth user if the Firestore write fails.
 */
export async function createCourierAccount(input: CreateCourierInput): Promise<string> {
  const cleanEmail = input.email.trim();
  const cleanName = input.name.trim();
  const cleanPhone = input.phone.trim();
  const initialPassword =
    input.sendInviteReset || !input.password?.trim() ? generateTempPassword() : input.password;

  const { secondaryApp, secondaryAuth } = initSecondaryAuth('secondary-courier');

  try {
    const credential = await createUserWithEmailAndPassword(secondaryAuth, cleanEmail, initialPassword);
    const createdUid = credential.user.uid;

    try {
      await setDoc(doc(db, 'users', createdUid), {
        name: cleanName,
        email: cleanEmail,
        phone: cleanPhone,
        role: 'COURIER',
        isAvailable: false,
        active: true,
        suspended: false,
        language: 'en',
        createdAt: serverTimestamp(),
      });
    } catch (firestoreError) {
      await deleteUser(credential.user);
      throw firestoreError;
    }

    if (input.sendInviteReset) {
      await sendPasswordResetEmail(secondaryAuth, cleanEmail);
    }

    await recordAuditLog('COURIER_CREATED', createdUid, {
      name: cleanName,
      email: cleanEmail,
      phone: cleanPhone,
      inviteResetSent: Boolean(input.sendInviteReset),
    });

    return createdUid;
  } finally {
    await signOut(secondaryAuth).catch(() => undefined);
    await deleteApp(secondaryApp).catch(() => undefined);
  }
}

/**
 * Updates courier profile fields (name, phone) and records an audit log entry.
 */
export async function updateCourierProfile(
  uid: string,
  updates: { name: string; phone: string },
): Promise<void> {
  const cleanName = updates.name.trim();
  const cleanPhone = updates.phone.trim();
  await updateDoc(doc(db, 'users', uid), {
    name: cleanName,
    phone: cleanPhone,
  });
  await recordAuditLog('COURIER_UPDATED', uid, { name: cleanName, phone: cleanPhone });
}

/**
 * Activates, suspends, or deactivates a courier and records an audit log entry.
 */
export async function setCourierLifecycleStatus(
  uid: string,
  status: CourierLifecycleAction,
): Promise<void> {
  const payload =
    status === 'ACTIVE'
      ? { suspended: false, active: true }
      : status === 'SUSPENDED'
        ? { suspended: true, isAvailable: false }
        : { suspended: true, active: false, isAvailable: false };

  await updateDoc(doc(db, 'users', uid), payload);
  await recordAuditLog('COURIER_STATUS_CHANGED', uid, { status });
}

/**
 * Sends a Firebase password reset email to a courier so they can set a new password.
 */
export async function sendCourierPasswordReset(uid: string, email: string): Promise<void> {
  await sendPasswordResetEmail(auth, email.trim());
  await recordAuditLog('COURIER_PASSWORD_RESET_SENT', uid, { email: email.trim() });
}

/**
 * Suspends or reactivates a user (used for couriers in FR-13).
 */
export async function setUserSuspended(uid: string, suspended: boolean): Promise<void> {
  await updateDoc(doc(db, 'users', uid), {
    suspended,
    ...(suspended ? { isAvailable: false } : {}),
  });
  await recordAuditLog(suspended ? 'COURIER_SUSPENDED' : 'COURIER_REACTIVATED', uid, { suspended });
}

/**
 * Creates a RESTAURANT_ADMIN account using a secondary Firebase app instance
 * so the currently signed-in SUPER_ADMIN stays signed in.
 * Rolls back the Auth user if the Firestore write fails.
 */
export async function createRestaurantAdminAccount(
  input: CreateRestaurantAdminInput,
): Promise<string> {
  const { secondaryApp, secondaryAuth } = initSecondaryAuth('secondary-admin');

  try {
    const credential = await createUserWithEmailAndPassword(
      secondaryAuth,
      input.email.trim(),
      input.password,
    );
    const createdUserUid = credential.user.uid;

    try {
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
      await deleteUser(credential.user);
      throw firestoreError;
    }

    await recordAuditLog('RESTAURANT_ADMIN_CREATED', createdUserUid, {
      restaurantId: input.restaurantId,
      email: input.email.trim(),
    });

    return createdUserUid;
  } finally {
    await signOut(secondaryAuth).catch(() => undefined);
    await deleteApp(secondaryApp).catch(() => undefined);
  }
}
