import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { after, before, beforeEach, describe, it } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc } from 'firebase/firestore';

const PROJECT_ID = 'wakelni-c6fbd';
const RULES_PATH = path.resolve('..', 'firestore.rules');

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync(RULES_PATH, 'utf8'),
    },
  });
});

after(async () => {
  await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, 'users', 'super1'), {
      name: 'Super Admin',
      email: 'super@wakelni.tn',
      role: 'SUPER_ADMIN',
      suspended: false,
    });
    await setDoc(doc(db, 'restaurants', 'rest1'), {
      name: 'Djerba Grill',
      active: true,
      phone: '75000001',
      openingHours: '09:00-23:00',
    });
    await setDoc(doc(db, 'restaurants', 'rest2'), {
      name: 'Houmt Souk Pizza',
      active: false,
      phone: '75000002',
      openingHours: '10:00-22:00',
    });
    await setDoc(doc(db, 'users', 'restAdmin1'), {
      name: 'Rest Admin 1',
      email: 'ra1@wakelni.tn',
      role: 'RESTAURANT_ADMIN',
      restaurantId: 'rest1',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'client1'), {
      name: 'Client 1',
      email: 'c1@wakelni.tn',
      role: 'CLIENT',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'courier1'), {
      name: 'Courier 1',
      email: 'cour1@wakelni.tn',
      role: 'COURIER',
      suspended: false,
    });
    await setDoc(doc(db, 'orders', 'order1'), {
      clientId: 'client1',
      restaurantId: 'rest1',
      status: 'PLACED',
      total: 25,
    });
  });
});

describe('Stage 2 Firestore Rules', () => {
  it('denies anonymous reads on users, restaurants, settings, orders', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(anonDb, 'users', 'client1')));
    await assertFails(getDoc(doc(anonDb, 'restaurants', 'rest1')));
    await assertFails(getDoc(doc(anonDb, 'settings', 'delivery')));
    await assertFails(getDoc(doc(anonDb, 'orders', 'order1')));
  });

  it('allows signed-in users to read active restaurants, and only admin/super to read inactive', async () => {
    const clientDb = testEnv.authenticatedContext('client1').firestore();
    const superDb = testEnv.authenticatedContext('super1').firestore();

    await assertSucceeds(getDoc(doc(clientDb, 'restaurants', 'rest1')));
    await assertFails(getDoc(doc(clientDb, 'restaurants', 'rest2')));
    await assertSucceeds(getDoc(doc(superDb, 'restaurants', 'rest2')));
  });

  it('allows restaurant admin to update only phone and openingHours of their own restaurant', async () => {
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();

    await assertSucceeds(
      updateDoc(doc(ra1Db, 'restaurants', 'rest1'), {
        phone: '75111222',
        openingHours: '08:00-23:30',
      }),
    );

    // Negative: changing restaurant name
    await assertFails(updateDoc(doc(ra1Db, 'restaurants', 'rest1'), { name: 'Hacked Name' }));

    // Negative: editing another restaurant
    await assertFails(updateDoc(doc(ra1Db, 'restaurants', 'rest2'), { phone: '75999999' }));
  });

  it('enforces settings/delivery read for signed-in and write only for SUPER_ADMIN with valid values', async () => {
    const superDb = testEnv.authenticatedContext('super1').firestore();
    const clientDb = testEnv.authenticatedContext('client1').firestore();
    const courierDb = testEnv.authenticatedContext('courier1').firestore();

    await assertSucceeds(
      setDoc(doc(superDb, 'settings', 'delivery'), {
        baseFee: 2,
        pricePerKm: 0.5,
        currency: 'TND',
      }),
    );

    await assertSucceeds(getDoc(doc(clientDb, 'settings', 'delivery')));
    await assertSucceeds(getDoc(doc(courierDb, 'settings', 'delivery')));

    // Negative: client writing settings
    await assertFails(
      setDoc(doc(clientDb, 'settings', 'delivery'), {
        baseFee: 0,
        pricePerKm: 0,
        currency: 'TND',
      }),
    );

    // Negative: invalid negative fee by super admin
    await assertFails(
      setDoc(doc(superDb, 'settings', 'delivery'), {
        baseFee: -1,
        pricePerKm: 0.5,
        currency: 'TND',
      }),
    );
  });

  it('enforces RESTAURANT_ADMIN creation requires existing restaurantId and blocks client creating RESTAURANT_ADMIN', async () => {
    const superDb = testEnv.authenticatedContext('super1').firestore();
    const clientDb = testEnv.authenticatedContext('client1').firestore();

    // Positive: super admin creates RESTAURANT_ADMIN for existing rest1
    await assertSucceeds(
      setDoc(doc(superDb, 'users', 'newRa'), {
        name: 'New RA',
        email: 'newra@wakelni.tn',
        role: 'RESTAURANT_ADMIN',
        restaurantId: 'rest1',
        suspended: false,
      }),
    );

    // Negative: super admin creates RESTAURANT_ADMIN for missing restaurant
    await assertFails(
      setDoc(doc(superDb, 'users', 'badRa'), {
        name: 'Bad RA',
        email: 'badra@wakelni.tn',
        role: 'RESTAURANT_ADMIN',
        restaurantId: 'missing_rest',
        suspended: false,
      }),
    );

    // Negative: client creating a RESTAURANT_ADMIN document
    await assertFails(
      setDoc(doc(clientDb, 'users', 'clientFakeRa'), {
        name: 'Fake RA',
        email: 'fakera@wakelni.tn',
        role: 'RESTAURANT_ADMIN',
        restaurantId: 'rest1',
        suspended: false,
      }),
    );
  });

  it('allows SUPER_ADMIN to suspend couriers and read orders, while blocking others from reading orders', async () => {
    const superDb = testEnv.authenticatedContext('super1').firestore();
    const courierDb = testEnv.authenticatedContext('courier1').firestore();
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();

    await assertSucceeds(updateDoc(doc(superDb, 'users', 'courier1'), { suspended: true }));
    await assertSucceeds(getDoc(doc(superDb, 'orders', 'order1')));
    await assertFails(getDoc(doc(courierDb, 'orders', 'order1')));
    await assertFails(getDoc(doc(ra1Db, 'orders', 'order1')));
  });
});

