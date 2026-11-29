import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

/**
 * Dev helper: creates a temporary CLIENT test user + a valid PLACED order
 * for the given restaurantId using Firebase REST APIs and live security rules.
 * Usage: npm run dev:create-test-order -- <restaurantId>
 */
process.loadEnvFile('.env');

const apiKey = process.env.VITE_FIREBASE_API_KEY?.trim();
const projectId = process.env.VITE_FIREBASE_PROJECT_ID?.trim();
const restaurantId = process.argv[2]?.trim();

if (!apiKey || !projectId) {
  console.error('Missing VITE_FIREBASE_API_KEY or VITE_FIREBASE_PROJECT_ID in web/.env');
  process.exit(1);
}

if (!restaurantId) {
  console.error('Usage: npm run dev:create-test-order -- <restaurantId>');
  process.exit(1);
}

const firestoreBase = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
  projectId,
)}/databases/(default)/documents`;

const testEmail = `wakelni-client-${Date.now()}@example.com`;
const testPassword = `Wakelni!${crypto.randomUUID().slice(0, 12)}`;

async function main() {
  // 1. Create temporary CLIENT Auth user
  const signUpRes = await fetch(
    `https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=${encodeURIComponent(apiKey)}`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: testEmail,
        password: testPassword,
        returnSecureToken: true,
      }),
    },
  );
  const signUpData = await signUpRes.json();
  if (!signUpRes.ok || !signUpData.idToken || !signUpData.localId) {
    throw new Error(`Auth signUp failed (HTTP ${signUpRes.status})`);
  }

  const uid = signUpData.localId;
  const idToken = signUpData.idToken;
  const nowIso = new Date().toISOString();

  // 2. Create users/{uid} with role CLIENT and suspended: false
  const userRes = await fetch(`${firestoreBase}/users/${uid}?currentDocument.exists=false`, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${idToken}`,
    },
    body: JSON.stringify({
      fields: {
        name: { stringValue: 'Test Client Djerba' },
        email: { stringValue: testEmail },
        phone: { stringValue: '20 123 456' },
        role: { stringValue: 'CLIENT' },
        suspended: { booleanValue: false },
        language: { stringValue: 'en' },
        createdAt: { timestampValue: nowIso },
      },
    }),
  });
  if (!userRes.ok) {
    const errText = await userRes.text();
    throw new Error(`Failed to create users/${uid}: ${errText}`);
  }

  // 3. Create valid PLACED order for restaurantId
  const orderRes = await fetch(`${firestoreBase}/orders`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${idToken}`,
    },
    body: JSON.stringify({
      fields: {
        clientId: { stringValue: uid },
        clientName: { stringValue: 'Test Client Djerba' },
        clientPhone: { stringValue: '20 123 456' },
        restaurantId: { stringValue: restaurantId },
        courierId: { nullValue: null },
        items: {
          arrayValue: {
            values: [
              {
                mapValue: {
                  fields: {
                    menuItemId: { stringValue: 'sample-item-1' },
                    nameSnapshot: { stringValue: 'Couscous Djerbien' },
                    priceSnapshot: { doubleValue: 18.5 },
                    quantity: { integerValue: '1' },
                  },
                },
              },
            ],
          },
        },
        subtotal: { doubleValue: 18.5 },
        deliveryFee: { doubleValue: 2.5 },
        distanceKm: { doubleValue: 3.0 },
        total: { doubleValue: 21.0 },
        deliveryAddress: {
          mapValue: {
            fields: {
              label: { stringValue: 'Home' },
              street: { stringValue: 'Avenue Habib Bourguiba' },
              city: { stringValue: 'Houmt Souk' },
              location: {
                mapValue: {
                  fields: {
                    lat: { doubleValue: 33.875 },
                    lng: { doubleValue: 10.857 },
                  },
                },
              },
            },
          },
        },
        paymentMethod: { stringValue: 'CASH' },
        status: { stringValue: 'PLACED' },
        statusHistory: {
          arrayValue: {
            values: [
              {
                mapValue: {
                  fields: {
                    status: { stringValue: 'PLACED' },
                    at: { timestampValue: nowIso },
                    by: { stringValue: uid },
                  },
                },
              },
            ],
          },
        },
        createdAt: { timestampValue: nowIso },
        updatedAt: { timestampValue: nowIso },
      },
    }),
  });

  const orderData = await orderRes.json();
  if (!orderRes.ok || !orderData.name) {
    throw new Error(`Failed to create test order: ${JSON.stringify(orderData)}`);
  }

  const orderId = orderData.name.split('/').pop();
  const statePath = path.resolve('.test-order-state.json');
  fs.writeFileSync(
    statePath,
    JSON.stringify({ uid, email: testEmail, password: testPassword, orderId }, null, 2),
  );

  console.log('\n=== Test Order Created ===');
  console.log('Test Client Email:', testEmail);
  console.log('Test Client Password:', testPassword);
  console.log('Test Client UID:', uid);
  console.log('Order ID:', orderId);
  console.log('Restaurant ID:', restaurantId);
}

main().catch((err) => {
  console.error('Error:', err.message);
  process.exit(1);
});

