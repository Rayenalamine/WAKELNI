import { initializeApp } from 'firebase/app';
import { connectAuthEmulator, getAuth } from 'firebase/auth';
import { connectFirestoreEmulator, getFirestore } from 'firebase/firestore';

/**
 * Firebase configuration loaded from Vite environment variables (web/.env).
 * Vite only exposes variables prefixed with VITE_ to the browser bundle.
 */
export const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

const QA_STORAGE_KEY = 'wakelni_qa_emulator';

/**
 * Returns true when the web app is pointed at the isolated local Firebase Auth + Firestore Emulators.
 * Triggered by VITE_USE_FIREBASE_EMULATOR=true, ?qa=emulator, or localStorage toggle.
 */
export function isQaEmulatorMode(): boolean {
  if (typeof window !== 'undefined') {
    const params = new URLSearchParams(window.location.search);
    if (params.get('qa') === 'emulator') {
      window.localStorage.setItem(QA_STORAGE_KEY, 'true');
      return true;
    }
    if (params.get('qa') === 'prod') {
      window.localStorage.setItem(QA_STORAGE_KEY, 'false');
      return false;
    }
    const stored = window.localStorage.getItem(QA_STORAGE_KEY);
    if (stored === 'true') return true;
    if (stored === 'false') return false;
  }
  return import.meta.env.VITE_USE_FIREBASE_EMULATOR === 'true';
}

export function setQaEmulatorMode(enabled: boolean): void {
  if (typeof window === 'undefined') return;
  window.localStorage.setItem(QA_STORAGE_KEY, enabled ? 'true' : 'false');
  window.location.reload();
}

// Initialize the primary Firebase application instance.
export const app = initializeApp(firebaseConfig);

// Export Firebase Authentication and Cloud Firestore instances for services.
export const auth = getAuth(app);
export const db = getFirestore(app);

if (isQaEmulatorMode() && typeof window !== 'undefined') {
  const host = window.location.hostname || '127.0.0.1';
  connectAuthEmulator(auth, `http://${host}:9099`, { disableWarnings: true });
  connectFirestoreEmulator(db, host, 8090);
}

