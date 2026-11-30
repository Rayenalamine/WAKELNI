import {
  addDoc,
  collection,
  doc,
  onSnapshot,
  serverTimestamp,
  updateDoc,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../config/firebase';
import { DJERBA_PROSPECT_LEADS } from '../data/djerbaLeadsData';
import type { LeadStatus, RestaurantLead } from '../types/models';

export function subscribeToRestaurantLeads(
  onData: (leads: RestaurantLead[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'restaurantLeads'),
    (snap) => {
      const list = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<RestaurantLead, 'id'>),
      }));
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function importDjerbaProspects(
  existingNames: Set<string>,
): Promise<number> {
  let added = 0;
  for (const lead of DJERBA_PROSPECT_LEADS) {
    if (existingNames.has(lead.businessName.toLowerCase())) continue;
    await addDoc(collection(db, 'restaurantLeads'), {
      ...lead,
      createdAt: serverTimestamp(),
    });
    added += 1;
  }
  return added;
}

export async function updateLeadStatus(
  leadId: string,
  status: LeadStatus,
  notes?: string,
): Promise<void> {
  await updateDoc(doc(db, 'restaurantLeads', leadId), {
    status,
    ...(notes !== undefined ? { notes } : {}),
    updatedAt: serverTimestamp(),
  });
}

