import fs from 'node:fs';
import path from 'node:path';
import { after, before, beforeEach, describe, it } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { arrayUnion, doc, getDoc, setDoc, updateDoc } from 'firebase/firestore';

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

function buildValidOrder(clientId, restaurantId, overrides = {}) {
  return {
    clientId,
    clientName: 'Client One',
    clientPhone: '20111222',
    restaurantId,
    courierId: null,
    items: [
      { menuItemId: 'item1', nameSnapshot: 'Couscous', priceSnapshot: 18, quantity: 1 },
    ],
    subtotal: 18,
    deliveryFee: 2,
    distanceKm: 2.5,
    total: 20,
    deliveryAddress: {
      label: 'Home',
      street: 'Rue de la Plage',
      city: 'Houmt Souk',
      location: { lat: 33.88, lng: 10.86 },
    },
    paymentMethod: 'CASH',
    status: 'PLACED',
    statusHistory: [{ status: 'PLACED', at: '2026-01-01T00:00:00.000Z', by: clientId }],
    ...overrides,
  };
}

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
    await setDoc(doc(db, 'users', 'restAdmin2'), {
      name: 'Rest Admin 2',
      email: 'ra2@wakelni.tn',
      role: 'RESTAURANT_ADMIN',
      restaurantId: 'rest2',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'client1'), {
      name: 'Client 1',
      email: 'c1@wakelni.tn',
      role: 'CLIENT',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'client2'), {
      name: 'Client 2',
      email: 'c2@wakelni.tn',
      role: 'CLIENT',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'courier1'), {
      name: 'Courier 1',
      email: 'cour1@wakelni.tn',
      role: 'COURIER',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'courier2'), {
      name: 'Courier 2',
      email: 'cour2@wakelni.tn',
      role: 'COURIER',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'courierSuspended'), {
      name: 'Suspended Courier',
      email: 'sc@wakelni.tn',
      role: 'COURIER',
      suspended: true,
    });
  });
});

describe('Stage 4 Complete Firestore Rules', () => {
  it('denies anonymous reads across all collections', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(anonDb, 'users', 'client1')));
    await assertFails(getDoc(doc(anonDb, 'restaurants', 'rest1')));
    await assertFails(getDoc(doc(anonDb, 'settings', 'delivery')));
    await assertFails(getDoc(doc(anonDb, 'orders', 'order1')));
    await assertFails(getDoc(doc(anonDb, 'orderTracking', 'order1')));
  });

  it('enforces addresses owner-only read/write with location validation', async () => {
    const c1Db = testEnv.authenticatedContext('client1').firestore();
    const c2Db = testEnv.authenticatedContext('client2').firestore();

    await assertSucceeds(
      setDoc(doc(c1Db, 'users', 'client1', 'addresses', 'addr1'), {
        label: 'Home',
        street: 'Av Habib Bourguiba',
        city: 'Houmt Souk',
        location: { lat: 33.88, lng: 10.86 },
      }),
    );
    await assertFails(getDoc(doc(c2Db, 'users', 'client1', 'addresses', 'addr1')));
    await assertFails(
      setDoc(doc(c1Db, 'users', 'client1', 'addresses', 'addrBad'), {
        label: 'Bad',
        street: 'Street',
        city: 'City',
        location: { lat: 'not-a-number', lng: 10.86 },
      }),
    );
  });

  it('enforces menuItems signed-in read and own restaurant admin write', async () => {
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();
    const ra2Db = testEnv.authenticatedContext('restAdmin2').firestore();
    const c1Db = testEnv.authenticatedContext('client1').firestore();

    await assertSucceeds(
      setDoc(doc(ra1Db, 'restaurants', 'rest1', 'menuItems', 'item1'), {
        name: 'Brik',
        price: 4.5,
        available: true,
      }),
    );
    await assertSucceeds(getDoc(doc(c1Db, 'restaurants', 'rest1', 'menuItems', 'item1')));
    await assertFails(
      setDoc(doc(ra2Db, 'restaurants', 'rest1', 'menuItems', 'item2'), {
        name: 'Hack',
        price: 1,
        available: true,
      }),
    );
  });

  it('runs complete order lifecycle PLACED -> ACCEPTED -> PREPARING -> READY -> taken -> PICKED_UP -> DELIVERED with append-only statusHistory and orderTracking', async () => {
    const c1Db = testEnv.authenticatedContext('client1').firestore();
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();
    const cour1Db = testEnv.authenticatedContext('courier1').firestore();
    const superDb = testEnv.authenticatedContext('super1').firestore();

    // 1. Client creates PLACED order
    await assertSucceeds(setDoc(doc(c1Db, 'orders', 'ord1'), buildValidOrder('client1', 'rest1')));

    // 2. Restaurant admin: PLACED -> ACCEPTED -> PREPARING -> READY
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ord1'), {
        status: 'ACCEPTED',
        updatedAt: 't1',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: '2026-01-01T00:01:00.000Z', by: 'restAdmin1' }),
      }),
    );
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ord1'), {
        status: 'PREPARING',
        updatedAt: 't2',
        statusHistory: arrayUnion({ status: 'PREPARING', at: '2026-01-01T00:02:00.000Z', by: 'restAdmin1' }),
      }),
    );
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ord1'), {
        status: 'READY',
        updatedAt: 't3',
        statusHistory: arrayUnion({ status: 'READY', at: '2026-01-01T00:03:00.000Z', by: 'restAdmin1' }),
      }),
    );

    // 3. Courier1 takes READY untaken order
    await assertSucceeds(
      updateDoc(doc(cour1Db, 'orders', 'ord1'), { courierId: 'courier1', updatedAt: 't4' }),
    );

    // 4. Courier1 writes orderTracking while READY/PICKED_UP; client1 and super1 can read
    await assertSucceeds(
      setDoc(doc(cour1Db, 'orderTracking', 'ord1'), { courierId: 'courier1', lat: 33.88, lng: 10.86 }),
    );
    await assertSucceeds(getDoc(doc(c1Db, 'orderTracking', 'ord1')));
    await assertSucceeds(getDoc(doc(superDb, 'orderTracking', 'ord1')));

    // 5. Courier1: READY -> PICKED_UP -> DELIVERED
    await assertSucceeds(
      updateDoc(doc(cour1Db, 'orders', 'ord1'), {
        status: 'PICKED_UP',
        updatedAt: 't5',
        statusHistory: arrayUnion({ status: 'PICKED_UP', at: '2026-01-01T00:04:00.000Z', by: 'courier1' }),
      }),
    );
    await assertSucceeds(
      updateDoc(doc(cour1Db, 'orders', 'ord1'), {
        status: 'DELIVERED',
        updatedAt: 't6',
        statusHistory: arrayUnion({ status: 'DELIVERED', at: '2026-01-01T00:05:00.000Z', by: 'courier1' }),
      }),
    );
  });

  it('protects statusHistory against wiping, altering past entries, or spoofing actor', async () => {
    const c1Db = testEnv.authenticatedContext('client1').firestore();
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();

    await assertSucceeds(setDoc(doc(c1Db, 'orders', 'ordHist'), buildValidOrder('client1', 'rest1')));

    // Negative: wiping statusHistory to []
    await assertFails(
      updateDoc(doc(ra1Db, 'orders', 'ordHist'), {
        status: 'ACCEPTED',
        updatedAt: 't1',
        statusHistory: [],
      }),
    );

    // Negative: altering earlier entry while appending
    await assertFails(
      updateDoc(doc(ra1Db, 'orders', 'ordHist'), {
        status: 'ACCEPTED',
        updatedAt: 't1',
        statusHistory: [
          { status: 'PLACED', at: 'tampered', by: 'someone_else' },
          { status: 'ACCEPTED', at: 't1', by: 'restAdmin1' },
        ],
      }),
    );

    // Negative: spoofing 'by' in new history entry
    await assertFails(
      updateDoc(doc(ra1Db, 'orders', 'ordHist'), {
        status: 'ACCEPTED',
        updatedAt: 't1',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: '2026-01-01T00:01:00.000Z', by: 'super1' }),
      }),
    );
  });

  it('rejects invalid order creations (wrong total, status ACCEPTED, inactive restaurant)', async () => {
    const c1Db = testEnv.authenticatedContext('client1').firestore();

    await assertFails(
      setDoc(doc(c1Db, 'orders', 'badTotal'), buildValidOrder('client1', 'rest1', { total: 999 })),
    );
    await assertFails(
      setDoc(doc(c1Db, 'orders', 'badStatus'), buildValidOrder('client1', 'rest1', { status: 'ACCEPTED' })),
    );
    await assertFails(
      setDoc(doc(c1Db, 'orders', 'inactiveRest'), buildValidOrder('client1', 'rest2')),
    );
  });

  it('rejects invalid order reads and transitions across roles', async () => {
    const c1Db = testEnv.authenticatedContext('client1').firestore();
    const c2Db = testEnv.authenticatedContext('client2').firestore();
    const ra1Db = testEnv.authenticatedContext('restAdmin1').firestore();
    const ra2Db = testEnv.authenticatedContext('restAdmin2').firestore();
    const cour1Db = testEnv.authenticatedContext('courier1').firestore();
    const cour2Db = testEnv.authenticatedContext('courier2').firestore();
    const courSuspDb = testEnv.authenticatedContext('courierSuspended').firestore();

    await assertSucceeds(setDoc(doc(c1Db, 'orders', 'ordNeg'), buildValidOrder('client1', 'rest1')));

    // Client reading someone else's order
    await assertFails(getDoc(doc(c2Db, 'orders', 'ordNeg')));

    // Client setting status ACCEPTED
    await assertFails(
      updateDoc(doc(c1Db, 'orders', 'ordNeg'), {
        status: 'ACCEPTED',
        updatedAt: 't',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: 't', by: 'client1' }),
      }),
    );

    // Restaurant admin of ANOTHER restaurant reading or updating
    await assertFails(getDoc(doc(ra2Db, 'orders', 'ordNeg')));
    await assertFails(
      updateDoc(doc(ra2Db, 'orders', 'ordNeg'), {
        status: 'ACCEPTED',
        updatedAt: 't',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: 't', by: 'restAdmin2' }),
      }),
    );

    // Changing total or items after creation
    await assertFails(updateDoc(doc(ra1Db, 'orders', 'ordNeg'), { total: 1 }));

    // Skipping a state: PLACED -> ACCEPTED -> READY
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ordNeg'), {
        status: 'ACCEPTED',
        updatedAt: 't1',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: 't1', by: 'restAdmin1' }),
      }),
    );
    await assertFails(
      updateDoc(doc(ra1Db, 'orders', 'ordNeg'), {
        status: 'READY',
        updatedAt: 't2',
        statusHistory: arrayUnion({ status: 'READY', at: 't2', by: 'restAdmin1' }),
      }),
    );

    // Advance properly to READY
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ordNeg'), {
        status: 'PREPARING',
        updatedAt: 't3',
        statusHistory: arrayUnion({ status: 'PREPARING', at: 't3', by: 'restAdmin1' }),
      }),
    );
    await assertSucceeds(
      updateDoc(doc(ra1Db, 'orders', 'ordNeg'), {
        status: 'READY',
        updatedAt: 't4',
        statusHistory: arrayUnion({ status: 'READY', at: 't4', by: 'restAdmin1' }),
      }),
    );

    // Suspended courier reading or taking
    await assertFails(getDoc(doc(courSuspDb, 'orders', 'ordNeg')));
    await assertFails(
      updateDoc(doc(courSuspDb, 'orders', 'ordNeg'), { courierId: 'courierSuspended', updatedAt: 't5' }),
    );

    // Courier1 takes order
    await assertSucceeds(
      updateDoc(doc(cour1Db, 'orders', 'ordNeg'), { courierId: 'courier1', updatedAt: 't6' }),
    );

    // Courier2 taking already taken order
    await assertFails(
      updateDoc(doc(cour2Db, 'orders', 'ordNeg'), { courierId: 'courier2', updatedAt: 't7' }),
    );

    // Non-assigned courier writing orderTracking
    await assertFails(
      setDoc(doc(cour2Db, 'orderTracking', 'ordNeg'), { courierId: 'courier2', lat: 33.88, lng: 10.86 }),
    );

    // Courier setting DELIVERED directly from READY (skipping PICKED_UP)
    await assertFails(
      updateDoc(doc(cour1Db, 'orders', 'ordNeg'), {
        status: 'DELIVERED',
        updatedAt: 't8',
        statusHistory: arrayUnion({ status: 'DELIVERED', at: 't8', by: 'courier1' }),
      }),
    );
  });

  it('enforces marketplace partner onboarding, leads isolation, and ledger rules', async () => {
    const superDb = testEnv.authenticatedContext('super1').firestore();
    const client1Db = testEnv.authenticatedContext('client1').firestore();
    const client2Db = testEnv.authenticatedContext('client2').firestore();

    // Applicant can submit own partner application, but cannot self-approve
    await assertSucceeds(
      setDoc(doc(client1Db, 'restaurantApplications', 'app1'), {
        applicantUid: 'client1',
        restaurantName: 'New Partner',
        status: 'SUBMITTED',
        termsAccepted: true,
      }),
    );
    await assertFails(
      setDoc(doc(client1Db, 'restaurantApplications', 'app2'), {
        applicantUid: 'client1',
        restaurantName: 'Self Approved',
        status: 'APPROVED',
        termsAccepted: true,
      }),
    );
    await assertFails(getDoc(doc(client2Db, 'restaurantApplications', 'app1')));

    // Restaurant leads are strictly Super Admin only
    await assertSucceeds(
      setDoc(doc(superDb, 'restaurantLeads', 'lead1'), {
        businessName: 'Essofra Restaurant',
        status: 'PROSPECT',
        isPartner: false,
        orderingEnabled: false,
      }),
    );
    await assertFails(getDoc(doc(client1Db, 'restaurantLeads', 'lead1')));

    // Financial ledger is write-protected from clients
    await assertFails(
      setDoc(doc(client1Db, 'financialLedger', 'f1'), {
        orderId: 'o1',
        restaurantId: 'rest1',
        customerTotal: 50,
      }),
    );

    // Support cases: client can open own case, cannot read other's case
    await assertSucceeds(
      setDoc(doc(client1Db, 'supportCases', 'case1'), {
        reporterUid: 'client1',
        status: 'OPEN',
        description: 'Missing item',
      }),
    );
    await assertFails(getDoc(doc(client2Db, 'supportCases', 'case1')));
  });

  it('enforces verified DELIVERED-order reviews and prevents unverified or cross-user reviews', async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore();
      await setDoc(doc(adminDb, 'users', 'client1'), { name: 'Client 1', role: 'CLIENT', suspended: false });
      await setDoc(doc(adminDb, 'users', 'client2'), { name: 'Client 2', role: 'CLIENT', suspended: false });
      await setDoc(doc(adminDb, 'orders', 'ordPlaced'), {
        clientId: 'client1',
        restaurantId: 'rest1',
        status: 'PLACED',
      });
      await setDoc(doc(adminDb, 'orders', 'ordDelivered'), {
        clientId: 'client1',
        restaurantId: 'rest1',
        status: 'DELIVERED',
      });
    });

    const client1Db = testEnv.authenticatedContext('client1').firestore();
    const client2Db = testEnv.authenticatedContext('client2').firestore();

    // Cannot review a PLACED order
    await assertFails(
      setDoc(doc(client1Db, 'reviews', 'rev1'), {
        orderId: 'ordPlaced',
        restaurantId: 'rest1',
        clientId: 'client1',
        rating: 5,
      }),
    );
    // Cannot review another customer's DELIVERED order
    await assertFails(
      setDoc(doc(client2Db, 'reviews', 'rev2'), {
        orderId: 'ordDelivered',
        restaurantId: 'rest1',
        clientId: 'client2',
        rating: 5,
      }),
    );
    // Can review own DELIVERED order for matching restaurant
    await assertSucceeds(
      setDoc(doc(client1Db, 'reviews', 'rev3'), {
        orderId: 'ordDelivered',
        restaurantId: 'rest1',
        clientId: 'client1',
        rating: 5,
        comment: 'Fresh and fast',
      }),
    );
  });
});
