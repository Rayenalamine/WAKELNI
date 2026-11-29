import { doc, getDoc, updateDoc } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { UserProfile } from '../types/models';

/**
 * Fetches a user's profile document from Firestore: users/{uid}.
 * Returns null if the document does not exist.
 */
export async function getUserProfile(uid: string): Promise<UserProfile | null> {
  const userRef = doc(db, 'users', uid);
  const snapshot = await getDoc(userRef);

  if (!snapshot.exists()) {
    return null;
  }

  return {
    id: snapshot.id,
    ...(snapshot.data() as Omit<UserProfile, 'id'>),
  };
}

/**
 * Persists the user's preferred UI language in users/{uid}.language.
 */
export async function updateUserLanguage(uid: string, language: string): Promise<void> {
  await updateDoc(doc(db, 'users', uid), { language });
}

