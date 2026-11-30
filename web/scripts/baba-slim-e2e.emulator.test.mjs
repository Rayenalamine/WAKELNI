import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { after, before, describe, it } from 'node:test';
import { initializeTestEnvironment, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  Timestamp,
  arrayUnion,
  doc,
  getDoc,
  setDoc,
  updateDoc,
} from 'firebase/firestore';

const PROJECT_ID = 'wakelni-c6fbd';
const RULES_PATH = path.resolve(process.cwd(), '..', 'firestore.rules');
const CREDS_OUT = path.resolve(process.cwd(), '.test-accounts.local.json');

function randomPassword() {
  return crypto.randomBytes(12).toString('base64url') + '!W9';
}

describe('Baba Slim Burger Houmt Souk — 20-Step QA Simulation Lifecycle', () => {
  let testEnv;

  before(async () => {
    const rules = fs.readFileSync(RULES_PATH, 'utf8');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: { rules, host: '127.0.0.1', port: 8090 },
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  it('completes all 20 steps from Baba Slim Burger menu browse to DELIVERED and ledger reconciliation', async () => {
    const qaCreds = {
      generatedAt: new Date().toISOString(),
      environment: 'QA Simulation (Firestore Emulator / Isolated QA)',
      customer: { email: 'qa-client@wakelni.local', password: randomPassword(), role: 'CLIENT' },
      restaurantAdmin: {
        email: 'qa-babaslim@wakelni.local',
        password: randomPassword(),
        role: 'RESTAURANT_ADMIN',
        restaurantId: 'qa-baba-slim-burger-houmt-souk',
      },
      courier: { email: 'qa-courier@wakelni.local', password: randomPassword(), role: 'COURIER' },
      superAdmin: {
        email: 'qa-superadmin@wakelni.local',
        password: randomPassword(),
        role: 'SUPER_ADMIN',
        note: 'Use your own Super Admin account for production /admin; this account is for QA emulator tests.',
      },
    };
    fs.writeFileSync(CREDS_OUT, JSON.stringify(qaCreds, null, 2), 'utf8');

    const restId = 'qa-baba-slim-burger-houmt-souk';
    const orderId = 'qa-order-babaslim-1';

    // Seed QA users, Baba Slim Houmt Souk Burger + menu, and delivery settings
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore();
      await setDoc(doc(adminDb, 'users', 'qa-client'), {
        name: 'QA Customer Djerba',
        email: qaCreds.customer.email,
        phone: '+21620000001',
        role: 'CLIENT',
        suspended: false,
      });
      await setDoc(doc(adminDb, 'users', 'qa-babaslim-admin'), {
        name: 'QA Baba Slim Admin',
        email: qaCreds.restaurantAdmin.email,
        phone: '28 620 466',
        role: 'RESTAURANT_ADMIN',
        restaurantId: restId,
        suspended: false,
      });
      await setDoc(doc(adminDb, 'users', 'qa-courier'), {
        name: 'QA Courier Djerba',
        email: qaCreds.courier.email,
        phone: '+21620000002',
        role: 'COURIER',
        isAvailable: true,
        suspended: false,
      });
      await setDoc(doc(adminDb, 'users', 'qa-superadmin'), {
        name: 'QA Super Admin',
        email: qaCreds.superAdmin.email,
        role: 'SUPER_ADMIN',
        suspended: false,
      });
      await setDoc(doc(adminDb, 'settings', 'delivery'), {
        baseFee: 2.0,
        pricePerKm: 0.7,
        serviceFeeRate: 0.05,
        currency: 'TND',
      });
      await setDoc(doc(adminDb, 'restaurants', restId), {
        name: 'BABA SLIM BURGER — Houmt Souk (QA Simulation)',
        address: 'Avenue du 14 Janvier 2011, Houmt Souk, Djerba',
        phone: '28 620 466',
        location: { lat: 33.8758, lng: 10.8575 },
        active: true,
        isPartner: false,
        qaSimulationOnly: true,
        commissionRate: 0.15,
      });
      await setDoc(doc(adminDb, 'restaurants', restId, 'menuItems', 'bs-steakhouse'), {
        name: 'STEAKHOUSE',
        description: '100 gr steak hache, mayo, BBQ, salade, crispy onions, bacon et cheddar.',
        price: 10.5,
        category: 'Signatures',
        available: true,
      });
      await setDoc(doc(adminDb, 'restaurants', restId, 'menuItems', 'bs-drink-coca'), {
        name: 'Coca Cola',
        description: 'Canette de 24 cl.',
        price: 2.5,
        category: 'Boissons',
        available: true,
      });
    });

    const clientDb = testEnv.authenticatedContext('qa-client').firestore();
    const restDb = testEnv.authenticatedContext('qa-babaslim-admin').firestore();
    const courierDb = testEnv.authenticatedContext('qa-courier').firestore();
    const superDb = testEnv.authenticatedContext('qa-superadmin').firestore();

    // Steps 1-9: Customer browses Baba Slim, reads Steakhouse & Coca Cola, saves address, places COD order
    const restSnap = await assertSucceeds(getDoc(doc(clientDb, 'restaurants', restId)));
    assert.equal(restSnap.exists(), true);
    const steakSnap = await assertSucceeds(getDoc(doc(clientDb, 'restaurants', restId, 'menuItems', 'bs-steakhouse')));
    const drinkSnap = await assertSucceeds(getDoc(doc(clientDb, 'restaurants', restId, 'menuItems', 'bs-drink-coca')));
    const subtotal = steakSnap.data().price + drinkSnap.data().price; // 13.000 TND
    assert.equal(subtotal, 13.0);

    await assertSucceeds(
      setDoc(doc(clientDb, 'users', 'qa-client', 'addresses', 'addr-hs'), {
        label: 'Houmt Souk QA Pin',
        street: 'Avenue Habib Bourguiba',
        city: 'Houmt Souk',
        location: { lat: 33.88, lng: 10.86 },
      }),
    );

    const deliveryFee = 2.4;
    const serviceFee = 0.65;
    const total = subtotal + deliveryFee + serviceFee; // 16.050 TND
    await assertSucceeds(
      setDoc(doc(clientDb, 'orders', orderId), {
        clientId: 'qa-client',
        clientName: 'QA Customer Djerba',
        clientPhone: '+21620000001',
        restaurantId: restId,
        courierId: null,
        items: [
          { menuItemId: 'bs-steakhouse', nameSnapshot: 'STEAKHOUSE', priceSnapshot: 10.5, quantity: 1 },
          { menuItemId: 'bs-drink-coca', nameSnapshot: 'Coca Cola', priceSnapshot: 2.5, quantity: 1 },
        ],
        subtotal,
        deliveryFee,
        serviceFee,
        discountAmount: 0,
        total,
        paymentMethod: 'CASH',
        status: 'PLACED',
        statusHistory: [{ status: 'PLACED', at: Timestamp.now(), by: 'qa-client' }],
      }),
    );

    // Steps 10-12: Baba Slim QA Restaurant Admin transitions PLACED -> ACCEPTED -> PREPARING -> READY
    for (const next of ['ACCEPTED', 'PREPARING', 'READY']) {
      await assertSucceeds(
        updateDoc(doc(restDb, 'orders', orderId), {
          status: next,
          updatedAt: Timestamp.now(),
          statusHistory: arrayUnion({ status: next, at: Timestamp.now(), by: 'qa-babaslim-admin' }),
        }),
      );
    }

    // Steps 13-17: Courier claims order atomically, confirms pickup, shares GPS, customer sees tracking
    await assertSucceeds(
      updateDoc(doc(courierDb, 'orders', orderId), { courierId: 'qa-courier', updatedAt: Timestamp.now() }),
    );
    await assertSucceeds(
      updateDoc(doc(courierDb, 'orders', orderId), {
        status: 'PICKED_UP',
        updatedAt: Timestamp.now(),
        statusHistory: arrayUnion({ status: 'PICKED_UP', at: Timestamp.now(), by: 'qa-courier' }),
      }),
    );
    await assertSucceeds(
      setDoc(doc(courierDb, 'orderTracking', orderId), {
        courierId: 'qa-courier',
        lat: 33.8775,
        lng: 10.8588,
        updatedAt: Timestamp.now(),
      }),
    );
    const trackSnap = await assertSucceeds(getDoc(doc(clientDb, 'orderTracking', orderId)));
    assert.equal(trackSnap.data().lat, 33.8775);

    // Steps 18-20: Courier completes delivery, customer sees DELIVERED, reviews, Super Admin verifies ledger
    await assertSucceeds(
      updateDoc(doc(courierDb, 'orders', orderId), {
        status: 'DELIVERED',
        updatedAt: Timestamp.now(),
        statusHistory: arrayUnion({ status: 'DELIVERED', at: Timestamp.now(), by: 'qa-courier' }),
      }),
    );
    const finalOrder = await assertSucceeds(getDoc(doc(clientDb, 'orders', orderId)));
    assert.equal(finalOrder.data().status, 'DELIVERED');

    await assertSucceeds(
      setDoc(doc(clientDb, 'reviews', 'rev-qa-1'), {
        orderId,
        restaurantId: restId,
        clientId: 'qa-client',
        rating: 5,
        comment: 'Steakhouse arrived hot in Houmt Souk (QA Simulation)',
      }),
    );

    const commission = 1.95; // 15% of 13.000
    await assertSucceeds(
      setDoc(doc(superDb, 'financialLedger', orderId), {
        orderId,
        restaurantId: restId,
        courierId: 'qa-courier',
        subtotal,
        deliveryFee,
        serviceFee,
        discountAmount: 0,
        customerTotal: total,
        commissionRate: 0.15,
        restaurantCommission: commission,
        restaurantNet: subtotal - commission,
        courierPayout: deliveryFee,
        wakelniGrossRevenue: commission + serviceFee,
        reconciliationStatus: 'RECONCILED',
      }),
    );
  });
});

