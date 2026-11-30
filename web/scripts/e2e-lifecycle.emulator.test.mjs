import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';
import { after, before, beforeEach, describe, it } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  arrayUnion,
  collection,
  doc,
  getDoc,
  getDocs,
  query,
  runTransaction,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';

const PROJECT_ID = 'wakelni-c6fbd';
const RULES_PATH = path.resolve('..', 'firestore.rules');

let testEnv;

const TUNISIAN_RESTAURANTS = [
  {
    id: 'rest-dar-djerba',
    name: 'Dar Djerba Traditionnel',
    description: 'Cuisine tunisienne authentique et couscous traditionnel.',
    address: 'Avenue Habib Bourguiba, Houmt Souk, Djerba',
    location: { lat: 33.8758, lng: 10.8575 },
    phone: '75650101',
    openingHours: '11:00-23:00',
    active: true,
    menu: [
      { id: 'm1', name: 'Couscous with lamb', description: 'Semoule fine, agneau et légumes de saison.', price: 22.5, category: 'Traditional', available: true },
      { id: 'm2', name: 'Couscous with fish', description: 'Couscous djerbien au mérou frais.', price: 24.0, category: 'Traditional', available: true },
      { id: 'm3', name: 'Lablabi', description: 'Pois chiches chauds, harissa, cumin et œuf.', price: 6.5, category: 'Traditional', available: true },
      { id: 'm4', name: 'Ojja merguez', description: 'Sauce tomate épicée, merguez et œufs.', price: 13.0, category: 'Traditional', available: true },
    ],
  },
  {
    id: 'rest-street-houmt',
    name: 'Street Food Houmt Souk',
    description: 'Spécialités tunisiennes rapides: mlewi, chapati et fricassé.',
    address: 'Rue de la Poste, Houmt Souk, Djerba',
    location: { lat: 33.8764, lng: 10.8589 },
    phone: '75650202',
    openingHours: '10:00-01:00',
    active: true,
    menu: [
      { id: 'm5', name: 'Kafteji', description: 'Légumes frits, œuf et foie grillé.', price: 8.5, category: 'Fast Food', available: true },
      { id: 'm6', name: 'Chapati tunisien', description: 'Pain chapati garni thon, fromage et harissa.', price: 6.0, category: 'Fast Food', available: true },
      { id: 'm7', name: 'Mlewi', description: 'Galette feuilletée garnie au choix.', price: 5.5, category: 'Fast Food', available: true },
      { id: 'm8', name: 'Fricassé', description: 'Beignet salé garni thon, olives et pomme de terre.', price: 2.5, category: 'Fast Food', available: true },
    ],
  },
  {
    id: 'rest-pizzeria-midoun',
    name: 'Pizzeria Midoun',
    description: 'Pizzas tunisiennes au feu de bois et sandwichs.',
    address: 'Centre Ville, Midoun, Djerba',
    location: { lat: 33.8081, lng: 10.9923 },
    phone: '75650303',
    openingHours: '12:00-00:00',
    active: true,
    menu: [
      { id: 'm9', name: 'Tunisian brik with egg', description: 'Feuille de malsouka croustillante, thon et œuf.', price: 4.5, category: 'Starters', available: true },
      { id: 'm10', name: 'Tunisian pizza', description: 'Sauce tomate, thon, câpres, olives et mozzarella.', price: 15.5, category: 'Pizza', available: true },
      { id: 'm11', name: 'Tunisian salad', description: 'Tomates, concombres, oignons, olives et thon.', price: 5.0, category: 'Salads', available: true },
    ],
  },
  {
    id: 'rest-chez-fatma',
    name: 'Saveurs Chez Fatma',
    description: 'Plats faits maison et douceurs tunisiennes.',
    address: 'Route d’Ajim, Djerba',
    location: { lat: 33.7245, lng: 10.7521 },
    phone: '75650404',
    openingHours: '11:30-22:30',
    active: true,
    menu: [
      { id: 'm12', name: 'Makrouna', description: 'Pâtes tunisiennes sauce tomate piquante au poulet.', price: 16.0, category: 'Homemade', available: true },
      { id: 'm13', name: 'Bambalouni', description: 'Beignet tunisien traditionnel sucré.', price: 2.0, category: 'Desserts', available: true },
      { id: 'm14', name: 'Assida zgougou', description: 'Crème aux pignons de pin d’Alep.', price: 9.0, category: 'Desserts', available: false },
    ],
  },
];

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
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'users', 'super-admin-1'), {
      name: 'Super Admin',
      email: 'super@wakelni.tn',
      phone: '75000000',
      role: 'SUPER_ADMIN',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'rest-admin-1'), {
      name: 'Amira Trabelsi',
      email: 'amira.rest@wakelni.test',
      phone: '75650101',
      role: 'RESTAURANT_ADMIN',
      restaurantId: 'rest-dar-djerba',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'rest-admin-2'), {
      name: 'Sami Gharbi',
      email: 'sami.rest@wakelni.test',
      phone: '75650202',
      role: 'RESTAURANT_ADMIN',
      restaurantId: 'rest-street-houmt',
      suspended: false,
    });
    await setDoc(doc(db, 'users', 'courier-1'), {
      name: 'Karim Ben Ali',
      email: 'karim.courier@wakelni.test',
      phone: '55123456',
      role: 'COURIER',
      suspended: false,
      isAvailable: true,
    });
    await setDoc(doc(db, 'users', 'courier-2'), {
      name: 'Nizar Khelifi',
      email: 'nizar.courier@wakelni.test',
      phone: '55654321',
      role: 'COURIER',
      suspended: false,
      isAvailable: true,
    });
    await setDoc(doc(db, 'users', 'courier-suspended'), {
      name: 'Suspended Courier',
      email: 'suspended.courier@wakelni.test',
      phone: '55000000',
      role: 'COURIER',
      suspended: true,
      isAvailable: false,
    });
    await setDoc(doc(db, 'settings', 'delivery'), {
      baseFee: 2.0,
      pricePerKm: 0.7,
      currency: 'TND',
    });

    for (const r of TUNISIAN_RESTAURANTS) {
      const { menu, ...restData } = r;
      await setDoc(doc(db, 'restaurants', r.id), restData);
      for (const item of menu) {
        await setDoc(doc(db, 'restaurants', r.id, 'menuItems', item.id), item);
      }
    }
  });
});

describe('Wakelni End-to-End Tunisian Lifecycle (Firestore Emulator)', () => {
  it('completes full 15-step workflow from client registration to delivered history', async () => {
    const clientDb = testEnv.authenticatedContext('client-qa-1').firestore();
    const otherClientDb = testEnv.authenticatedContext('client-qa-2').firestore();
    const restAdmin1Db = testEnv.authenticatedContext('rest-admin-1').firestore();
    const restAdmin2Db = testEnv.authenticatedContext('rest-admin-2').firestore();
    const courier1Db = testEnv.authenticatedContext('courier-1').firestore();
    const courier2Db = testEnv.authenticatedContext('courier-2').firestore();
    const suspendedCourierDb = testEnv.authenticatedContext('courier-suspended').firestore();

    // 1. Customer registers own CLIENT profile
    await assertSucceeds(
      setDoc(doc(clientDb, 'users', 'client-qa-1'), {
        name: 'Youssef Ben Ali',
        email: 'qa.client@wakelni.test',
        phone: '20123456',
        role: 'CLIENT',
        suspended: false,
        language: 'en',
      }),
    );

    // 2. Customer reads active Tunisian restaurants and menu items
    const restaurantsSnap = await assertSucceeds(
      getDocs(query(collection(clientDb, 'restaurants'), where('active', '==', true))),
    );
    assert.equal(restaurantsSnap.size, 4);

    const menuSnap = await assertSucceeds(
      getDocs(collection(clientDb, 'restaurants', 'rest-dar-djerba', 'menuItems')),
    );
    assert.equal(menuSnap.size, 4);

    // 3. Customer adds delivery address
    await assertSucceeds(
      setDoc(doc(clientDb, 'users', 'client-qa-1', 'addresses', 'addr-1'), {
        label: 'Home',
        street: 'Rue Habib Thameur',
        city: 'Houmt Souk',
        location: { lat: 33.878, lng: 10.859 },
      }),
    );

    // 4. Customer creates COD order (2x Couscous with lamb = 45.000 TND + 3.000 fee = 48.000 TND)
    const orderRef = doc(clientDb, 'orders', 'order-tn-1');
    await assertSucceeds(
      setDoc(orderRef, {
        clientId: 'client-qa-1',
        clientName: 'Youssef Ben Ali',
        clientPhone: '20123456',
        restaurantId: 'rest-dar-djerba',
        courierId: null,
        items: [
          {
            menuItemId: 'm1',
            nameSnapshot: 'Couscous with lamb',
            priceSnapshot: 22.5,
            quantity: 2,
          },
        ],
        subtotal: 45.0,
        deliveryFee: 3.0,
        distanceKm: 1.4,
        total: 48.0,
        deliveryAddress: {
          label: 'Home',
          street: 'Rue Habib Thameur',
          city: 'Houmt Souk',
          location: { lat: 33.878, lng: 10.859 },
        },
        paymentMethod: 'CASH',
        status: 'PLACED',
        statusHistory: [{ status: 'PLACED', at: '2026-11-30T17:00:00Z', by: 'client-qa-1' }],
      }),
    );

    // 5. Wrong restaurant admin cannot transition Dar Djerba's order
    await assertFails(
      updateDoc(doc(restAdmin2Db, 'orders', 'order-tn-1'), {
        status: 'ACCEPTED',
        statusHistory: arrayUnion({ status: 'ACCEPTED', at: '2026-11-30T17:01:00Z', by: 'rest-admin-2' }),
      }),
    );

    // 6. Assigned Restaurant Admin progresses PLACED -> ACCEPTED -> PREPARING -> READY
    for (const nextStatus of ['ACCEPTED', 'PREPARING', 'READY']) {
      await assertSucceeds(
        updateDoc(doc(restAdmin1Db, 'orders', 'order-tn-1'), {
          status: nextStatus,
          statusHistory: arrayUnion({
            status: nextStatus,
            at: new Date().toISOString(),
            by: 'rest-admin-1',
          }),
        }),
      );
    }

    // 7. Courier discovers READY unassigned order; suspended courier is denied
    const readySnap = await assertSucceeds(
      getDocs(
        query(
          collection(courier1Db, 'orders'),
          where('status', '==', 'READY'),
          where('courierId', '==', null),
        ),
      ),
    );
    assert.equal(readySnap.size, 1);

    await assertFails(
      getDocs(
        query(
          collection(suspendedCourierDb, 'orders'),
          where('status', '==', 'READY'),
          where('courierId', '==', null),
        ),
      ),
    );

    // 8. Courier 1 claims atomically; Courier 2 cannot steal the same order
    await assertSucceeds(
      runTransaction(courier1Db, async (tx) => {
        const ref = doc(courier1Db, 'orders', 'order-tn-1');
        const snap = await tx.get(ref);
        assert.equal(snap.data().courierId, null);
        tx.update(ref, { courierId: 'courier-1', updatedAt: new Date().toISOString() });
      }),
    );
    await assertFails(
      updateDoc(doc(courier2Db, 'orders', 'order-tn-1'), {
        courierId: 'courier-2',
        updatedAt: new Date().toISOString(),
      }),
    );

    // 9. Courier 1 confirms pickup READY -> PICKED_UP
    await assertSucceeds(
      updateDoc(doc(courier1Db, 'orders', 'order-tn-1'), {
        status: 'PICKED_UP',
        updatedAt: new Date().toISOString(),
        statusHistory: arrayUnion({
          status: 'PICKED_UP',
          at: new Date().toISOString(),
          by: 'courier-1',
        }),
      }),
    );

    // 10. Courier 1 writes live GPS tracking; Customer reads orderTracking/{orderId}
    await assertSucceeds(
      setDoc(doc(courier1Db, 'orderTracking', 'order-tn-1'), {
        courierId: 'courier-1',
        lat: 33.8769,
        lng: 10.8582,
        updatedAt: new Date().toISOString(),
      }),
    );
    const trackSnap = await assertSucceeds(getDoc(doc(clientDb, 'orderTracking', 'order-tn-1')));
    assert.equal(trackSnap.data().lat, 33.8769);

    // 11. Courier 1 completes delivery PICKED_UP -> DELIVERED
    await assertSucceeds(
      updateDoc(doc(courier1Db, 'orders', 'order-tn-1'), {
        status: 'DELIVERED',
        updatedAt: new Date().toISOString(),
        statusHistory: arrayUnion({
          status: 'DELIVERED',
          at: new Date().toISOString(),
          by: 'courier-1',
        }),
      }),
    );

    // 12. Post-DELIVERED tracking writes are rejected
    await assertFails(
      setDoc(doc(courier1Db, 'orderTracking', 'order-tn-1'), {
        courierId: 'courier-1',
        lat: 33.878,
        lng: 10.859,
        updatedAt: new Date().toISOString(),
      }),
    );

    // 13. Courier 1 sees order in history; Customer sees DELIVERED; other client cannot read it
    const courierHistory = await assertSucceeds(
      getDocs(query(collection(courier1Db, 'orders'), where('courierId', '==', 'courier-1'))),
    );
    assert.equal(courierHistory.size, 1);
    assert.equal(courierHistory.docs[0].data().status, 'DELIVERED');

    const finalOrder = await assertSucceeds(getDoc(doc(clientDb, 'orders', 'order-tn-1')));
    assert.equal(finalOrder.data().status, 'DELIVERED');
    await assertFails(getDoc(doc(otherClientDb, 'orders', 'order-tn-1')));
  });
});
