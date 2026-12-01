import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import ts from 'typescript';
import { initializeApp } from 'firebase/app';
import {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  getAuth,
  signInWithEmailAndPassword,
} from 'firebase/auth';
import {
  Timestamp,
  connectFirestoreEmulator,
  doc,
  getFirestore,
  setDoc,
} from 'firebase/firestore';

const PROJECT_ID = 'wakelni-c6fbd';
const AUTH_HOST = process.env.AUTH_EMULATOR_HOST || '127.0.0.1:9099';
const FIRESTORE_HOST = process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8090';
const CREDS_PATH = path.resolve(process.cwd(), '.test-accounts.local.json');
const BABA_SLIM_DATA_PATH = path.resolve(process.cwd(), 'src/data/babaSlimVerifiedData.ts');

function loadBabaSlimData() {
  const tsSource = fs.readFileSync(BABA_SLIM_DATA_PATH, 'utf8');
  const js = ts.transpileModule(tsSource, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 },
  }).outputText;
  const mod = { exports: {} };
  vm.runInNewContext(js, { exports: mod.exports, module: mod });
  return {
    locations: mod.exports.BABA_SLIM_LOCATIONS || [],
    burgerMenu: mod.exports.BABA_SLIM_BURGER_MENU || [],
    pizzaMenu: mod.exports.BABA_SLIM_PIZZA_MENU || [],
  };
}

async function ensureAuthUser(auth, email, password) {
  try {
    const cred = await createUserWithEmailAndPassword(auth, email, password);
    return cred.user.uid;
  } catch (err) {
    if (err?.code === 'auth/email-already-in-use') {
      const cred = await signInWithEmailAndPassword(auth, email, password);
      return cred.user.uid;
    }
    throw err;
  }
}

function toFsVal(val) {
  if (val === null || val === undefined) return { nullValue: null };
  if (typeof val === 'boolean') return { booleanValue: val };
  if (typeof val === 'number') return Number.isInteger(val) ? { integerValue: String(val) } : { doubleValue: val };
  if (typeof val === 'string') return { stringValue: val };
  if (Array.isArray(val)) return { arrayValue: { values: val.map(toFsVal) } };
  if (typeof val === 'object') {
    const fields = {};
    for (const [k, v] of Object.entries(val)) fields[k] = toFsVal(v);
    return { mapValue: { fields } };
  }
  return { stringValue: String(val) };
}

async function seedOwnerDoc(collectionPath, docId, plainOrTypedFields, isPlain = false) {
  const fields = isPlain ? toFsVal(plainOrTypedFields).mapValue.fields : plainOrTypedFields;
  const [fsHost, fsPort] = FIRESTORE_HOST.split(':');
  const url = `http://${fsHost}:${fsPort}/v1/projects/${PROJECT_ID}/databases/(default)/documents/${collectionPath}/${docId}`;
  const res = await fetch(url, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      Authorization: 'Bearer owner',
    },
    body: JSON.stringify({ fields }),
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(`Failed owner PATCH ${collectionPath}/${docId}: ${res.status} ${text}`);
  }
}

async function main() {
  if (!fs.existsSync(CREDS_PATH)) {
    throw new Error(`Missing ${CREDS_PATH}. Run baba-slim-e2e.emulator.test.mjs first.`);
  }
  const creds = JSON.parse(fs.readFileSync(CREDS_PATH, 'utf8'));
  const { locations, burgerMenu, pizzaMenu } = loadBabaSlimData();

  const app = initializeApp({
    apiKey: 'demo-wakelni-qa-key',
    authDomain: `${PROJECT_ID}.firebaseapp.com`,
    projectId: PROJECT_ID,
  });
  const auth = getAuth(app);
  const db = getFirestore(app);

  connectAuthEmulator(auth, `http://${AUTH_HOST}`, { disableWarnings: true });
  const [fsHost, fsPort] = FIRESTORE_HOST.split(':');
  connectFirestoreEmulator(db, fsHost, Number(fsPort));

  const customerUid = await ensureAuthUser(auth, creds.customer.email, creds.customer.password);
  const restAdminUid = await ensureAuthUser(auth, creds.restaurantAdmin.email, creds.restaurantAdmin.password);
  const courierUid = await ensureAuthUser(auth, creds.courier.email, creds.courier.password);
  const superAdminUid = await ensureAuthUser(auth, creds.superAdmin.email, creds.superAdmin.password);

  await seedOwnerDoc('users', customerUid, {
    email: { stringValue: creds.customer.email },
    role: { stringValue: 'CLIENT' },
    name: { stringValue: 'Wakelni QA Customer' },
    phone: { stringValue: '+216 20 000 001' },
    active: { booleanValue: true },
    suspended: { booleanValue: false },
  });

  await seedOwnerDoc('users', restAdminUid, {
    email: { stringValue: creds.restaurantAdmin.email },
    role: { stringValue: 'RESTAURANT_ADMIN' },
    name: { stringValue: 'Baba Slim QA Manager' },
    restaurantId: { stringValue: creds.restaurantAdmin.restaurantId },
    active: { booleanValue: true },
    suspended: { booleanValue: false },
  });

  await seedOwnerDoc('users', courierUid, {
    email: { stringValue: creds.courier.email },
    role: { stringValue: 'COURIER' },
    name: { stringValue: 'Wakelni QA Courier' },
    phone: { stringValue: '+216 20 000 003' },
    active: { booleanValue: true },
    isAvailable: { booleanValue: true },
    suspended: { booleanValue: false },
  });

  await seedOwnerDoc('users', superAdminUid, {
    email: { stringValue: creds.superAdmin.email },
    role: { stringValue: 'SUPER_ADMIN' },
    name: { stringValue: 'Wakelni QA Super Admin' },
    active: { booleanValue: true },
    suspended: { booleanValue: false },
  });

  await signInWithEmailAndPassword(auth, creds.superAdmin.email, creds.superAdmin.password);

  const now = Timestamp.now();

  await seedOwnerDoc('couriers', courierUid, {
    name: { stringValue: 'Wakelni QA Courier' },
    phone: { stringValue: '+216 20 000 003' },
    vehicleType: { stringValue: 'Scooter' },
    isOnline: { booleanValue: true },
    activeOrderCount: { integerValue: '0' },
    currentLocation: {
      mapValue: {
        fields: {
          lat: { doubleValue: 33.876 },
          lng: { doubleValue: 10.858 },
        },
      },
    },
  });

  await setDoc(doc(db, 'settings', 'delivery'), {
    baseFee: 2.0,
    pricePerKm: 0.7,
    serviceFeeRate: 0.05,
    currency: 'TND',
    updatedAt: now,
  });

  await seedOwnerDoc('promos', 'WAKELNI10', {
    code: { stringValue: 'WAKELNI10' },
    discountType: { stringValue: 'PERCENT' },
    discountValue: { doubleValue: 10 },
    minOrderAmount: { doubleValue: 10 },
    maxDiscount: { doubleValue: 5 },
    active: { booleanValue: true },
  });

  for (const loc of locations) {
    const isQaOrderable = loc.id !== 'qa-baba-slim-burger-zarzis';
    await seedOwnerDoc(
      'restaurants',
      loc.id,
      {
        name: String(loc.name),
        description: `${loc.description} [QA Emulator Demo — PENDING_OWNER_PERMISSION]`,
        cuisineType: String(loc.cuisineType),
        address: String(loc.address),
        phone: String(loc.phone),
        openingHours: String(loc.openingHours),
        location: { lat: Number(loc.location.lat), lng: Number(loc.location.lng) },
        status: isQaOrderable ? 'ACTIVE' : 'INACTIVE',
        active: isQaOrderable,
        catalogStatus: 'PENDING_OWNER_PERMISSION',
        qaSimulationOnly: true,
        isPartner: false,
        isTemporarilyClosed: false,
        prepTimeMinutes: 20,
        deliveryFee: 2.5,
        commissionRate: 0.15,
        coverUrl: loc.coverUrl ? String(loc.coverUrl) : '',
        imageUrl: loc.coverUrl ? String(loc.coverUrl) : '',
        sourceUrl: String(loc.sourceUrl),
      },
      true,
    );

    const items = loc.menuType === 'PIZZA' ? pizzaMenu : burgerMenu;
    for (const item of items) {
      await seedOwnerDoc(
        `restaurants/${loc.id}/menuItems`,
        String(item.id),
        {
          name: String(item.name),
          description: String(item.description),
          price: Number(item.price),
          category: String(item.category),
          available: Boolean(item.available),
          imageUrl: item.imageUrl ? String(item.imageUrl) : '',
          ingredients: Array.isArray(item.ingredients) ? item.ingredients.map(String) : [],
          ingredientsVerified: Boolean(item.ingredientsVerified),
          priceConflict: Boolean(item.priceConflict),
          priceNote: String(item.priceNote || ''),
          sourceUrl: String(item.sourceUrl),
          verifiedAt: String(item.verifiedAt),
        },
        true,
      );
    }
  }

  console.log('QA_EMULATOR_SEEDED_OK', {
    customerUid,
    restAdminUid,
    courierUid,
    superAdminUid,
    restaurants: locations.length,
    burgerMenu: burgerMenu.length,
    pizzaMenu: pizzaMenu.length,
  });
  process.exit(0);
}

main().catch((err) => {
  console.error('QA_EMULATOR_SEED_FAILED', err);
  process.exit(1);
});
