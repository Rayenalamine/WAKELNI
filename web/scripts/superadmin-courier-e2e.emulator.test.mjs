import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { describe, it } from 'node:test';
import { deleteApp, initializeApp } from 'firebase/app';
import {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  getAuth,
  signInWithEmailAndPassword,
  signOut,
} from 'firebase/auth';
import {
  addDoc,
  collection,
  connectFirestoreEmulator,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';

const PROJECT_ID = 'wakelni-c6fbd';
const AUTH_URL = 'http://127.0.0.1:9099';
const FS_HOST = '127.0.0.1';
const FS_PORT = 8090;
const CREDS_PATH = path.resolve(process.cwd(), '.test-accounts.local.json');

describe('Super Admin Courier Management E2E (Auth + Firestore Emulator)', () => {
  it('allows SUPER_ADMIN to create a COURIER without signing out, blocks CLIENT self-registration as COURIER, and lets the courier sign in and go online', async () => {
    const creds = JSON.parse(fs.readFileSync(CREDS_PATH, 'utf8'));
    const adminApp = initializeApp(
      { apiKey: 'demo-key', authDomain: `${PROJECT_ID}.firebaseapp.com`, projectId: PROJECT_ID },
      `e2e-admin-${Date.now()}`,
    );
    const adminAuth = getAuth(adminApp);
    const adminDb = getFirestore(adminApp);
    connectAuthEmulator(adminAuth, AUTH_URL, { disableWarnings: true });
    connectFirestoreEmulator(adminDb, FS_HOST, FS_PORT);

    // 1. Sign in as SUPER_ADMIN
    const adminCred = await signInWithEmailAndPassword(
      adminAuth,
      creds.superAdmin.email,
      creds.superAdmin.password,
    );
    const superAdminUid = adminCred.user.uid;

    // 2. Create test courier via secondary Firebase app so Super Admin stays signed in
    const newCourierEmail = `qa-courier-test-${Date.now()}@wakelni.local`;
    const newCourierPassword = creds.courier.password;
    const secondaryApp = initializeApp(
      { apiKey: 'demo-key', authDomain: `${PROJECT_ID}.firebaseapp.com`, projectId: PROJECT_ID },
      `e2e-sec-${Date.now()}`,
    );
    const secondaryAuth = getAuth(secondaryApp);
    connectAuthEmulator(secondaryAuth, AUTH_URL, { disableWarnings: true });

    const createdCred = await createUserWithEmailAndPassword(
      secondaryAuth,
      newCourierEmail,
      newCourierPassword,
    );
    const newCourierUid = createdCred.user.uid;

    // Verify Super Admin is STILL signed in on the main app!
    assert.equal(adminAuth.currentUser?.uid, superAdminUid);

    await setDoc(doc(adminDb, 'users', newCourierUid), {
      name: 'QA Test Courier Created By Admin',
      email: newCourierEmail,
      phone: '+21620111222',
      role: 'COURIER',
      isAvailable: false,
      active: true,
      suspended: false,
      language: 'en',
      createdAt: serverTimestamp(),
    });

    await addDoc(collection(adminDb, 'auditLogs'), {
      action: 'COURIER_CREATED',
      targetUid: newCourierUid,
      performedBy: superAdminUid,
      details: { email: newCourierEmail },
      createdAt: serverTimestamp(),
    });

    await signOut(secondaryAuth);
    await deleteApp(secondaryApp);

    // 3. Verify Firestore profile & role == COURIER, initial offline status
    const courierDoc = await getDoc(doc(adminDb, 'users', newCourierUid));
    assert.equal(courierDoc.exists(), true);
    assert.equal(courierDoc.data()?.role, 'COURIER');
    assert.equal(courierDoc.data()?.isAvailable, false);
    assert.equal(courierDoc.data()?.suspended, false);

    // 4. Verify ordinary CLIENT cannot create a COURIER or read auditLogs
    const clientApp = initializeApp(
      { apiKey: 'demo-key', authDomain: `${PROJECT_ID}.firebaseapp.com`, projectId: PROJECT_ID },
      `e2e-client-${Date.now()}`,
    );
    const clientAuth = getAuth(clientApp);
    const clientDb = getFirestore(clientApp);
    connectAuthEmulator(clientAuth, AUTH_URL, { disableWarnings: true });
    connectFirestoreEmulator(clientDb, FS_HOST, FS_PORT);

    const clientCred = await signInWithEmailAndPassword(
      clientAuth,
      creds.customer.email,
      creds.customer.password,
    );
    await assert.rejects(
      setDoc(doc(clientDb, 'users', clientCred.user.uid + '_fake'), {
        name: 'Rogue Courier',
        email: 'rogue@wakelni.local',
        phone: '+21620000000',
        role: 'COURIER',
        suspended: false,
      }),
    );
    await assert.rejects(getDocs(collection(clientDb, 'auditLogs')));
    await deleteApp(clientApp);

    // 5. Log in as newly created courier, go online, and query READY orders
    const courierApp = initializeApp(
      { apiKey: 'demo-key', authDomain: `${PROJECT_ID}.firebaseapp.com`, projectId: PROJECT_ID },
      `e2e-courier-${Date.now()}`,
    );
    const courierAuth = getAuth(courierApp);
    const courierDb = getFirestore(courierApp);
    connectAuthEmulator(courierAuth, AUTH_URL, { disableWarnings: true });
    connectFirestoreEmulator(courierDb, FS_HOST, FS_PORT);

    await signInWithEmailAndPassword(courierAuth, newCourierEmail, newCourierPassword);
    await updateDoc(doc(courierDb, 'users', newCourierUid), { isAvailable: true });
    const updatedCourier = await getDoc(doc(courierDb, 'users', newCourierUid));
    assert.equal(updatedCourier.data()?.isAvailable, true);

    const readySnap = await getDocs(
      query(
        collection(courierDb, 'orders'),
        where('status', '==', 'READY'),
        where('courierId', '==', null),
      ),
    );
    assert.ok(Array.isArray(readySnap.docs));

    await deleteApp(courierApp);
    await deleteApp(adminApp);
  });
});

