import {
  addDoc,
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
import type { PartnerApplicationStatus, RestaurantApplication } from '../types/models';

export async function submitPartnerApplication(
  data: Omit<RestaurantApplication, 'id' | 'createdAt' | 'updatedAt'>,
): Promise<string> {
  const docRef = await addDoc(collection(db, 'restaurantApplications'), {
    ...data,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return docRef.id;
}

export function subscribeToOwnApplications(
  applicantUid: string,
  onData: (apps: RestaurantApplication[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  const q = query(
    collection(db, 'restaurantApplications'),
    where('applicantUid', '==', applicantUid),
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<RestaurantApplication, 'id'>),
      }));
      onData(list);
    },
    (err) => onError(err),
  );
}

export function subscribeToAllApplications(
  onData: (apps: RestaurantApplication[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'restaurantApplications'),
    (snap) => {
      const list = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<RestaurantApplication, 'id'>),
      }));
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function reviewPartnerApplication(params: {
  application: RestaurantApplication;
  nextStatus: PartnerApplicationStatus;
  reviewerUid: string;
  reviewNotes?: string;
  approvedCommissionRate?: number;
  activateRestaurant?: boolean;
}): Promise<{ restaurantId?: string }> {
  const appId = params.application.id;
  if (!appId) throw new Error('Application ID is missing.');

  let restaurantId = params.application.restaurantId;

  if (params.nextStatus === 'APPROVED' && !restaurantId) {
    const restRef = await addDoc(collection(db, 'restaurants'), {
      name: params.application.restaurantName,
      description: `${params.application.cuisineCategory} • Partner onboarded via Wakelni`,
      cuisineCategory: params.application.cuisineCategory,
      address: params.application.address,
      location: params.application.location,
      phone: params.application.phone,
      openingHours: '09:00-23:00',
      logoUrl: params.application.logoUrl ?? null,
      coverUrl: params.application.coverUrl ?? null,
      imageUrl: params.application.coverUrl ?? params.application.logoUrl ?? null,
      commissionRate: params.approvedCommissionRate ?? params.application.proposedCommissionRate,
      applicationId: appId,
      active: Boolean(params.activateRestaurant),
      isTemporarilyClosed: false,
      prepTimeMinutes: 25,
      createdAt: serverTimestamp(),
    });
    restaurantId = restRef.id;
  }

  await updateDoc(doc(db, 'restaurantApplications', appId), {
    status: params.nextStatus,
    reviewNotes: params.reviewNotes ?? '',
    reviewedBy: params.reviewerUid,
    ...(restaurantId ? { restaurantId } : {}),
    updatedAt: serverTimestamp(),
  });

  await addDoc(collection(db, 'auditLogs'), {
    actorUid: params.reviewerUid,
    action: `PARTNER_APPLICATION_${params.nextStatus}`,
    targetType: 'restaurantApplication',
    targetId: appId,
    metadata: {
      restaurantName: params.application.restaurantName,
      restaurantId: restaurantId ?? null,
      commissionRate: params.approvedCommissionRate ?? params.application.proposedCommissionRate,
      reviewNotes: params.reviewNotes ?? '',
    },
    createdAt: serverTimestamp(),
  });

  return { restaurantId };
}

