import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

/**
 * Dev helper: deletes the temporary test order, test user doc, and test Auth user
 * created by dev:create-test-order.
 */
process.loadEnvFile('.env');

const apiKey = process.env.VITE_FIREBASE_API_KEY?.trim();
const projectId = process.env.VITE_FIREBASE_PROJECT_ID?.trim();
const statePath = path.resolve('.test-order-state.json');

if (!fs.existsSync(statePath)) {
  console.log('No .test-order-state.json found. Nothing to clean up.');
  process.exit(0);
}

const state = JSON.parse(fs.readFileSync(statePath, 'utf8'));

async function main() {
  if (state.orderId) {
    spawnSync(
      'firebase',
      ['firestore:delete', `orders/${state.orderId}`, '--force', '--project', projectId],
      { shell: true, stdio: 'inherit' },
    );
  }

  if (state.uid) {
    spawnSync(
      'firebase',
      ['firestore:delete', `users/${state.uid}`, '--force', '--project', projectId],
      { shell: true, stdio: 'inherit' },
    );
  }

  if (state.email && state.password && apiKey) {
    const signInRes = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${encodeURIComponent(
        apiKey,
      )}`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: state.email,
          password: state.password,
          returnSecureToken: true,
        }),
      },
    );
    const signInData = await signInRes.json();
    if (signInRes.ok && signInData.idToken) {
      await fetch(
        `https://identitytoolkit.googleapis.com/v1/accounts:delete?key=${encodeURIComponent(apiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ idToken: signInData.idToken }),
        },
      );
      console.log('Deleted temporary test Auth user.');
    }
  }

  fs.unlinkSync(statePath);
  console.log('Cleaned up .test-order-state.json');
}

main().catch((err) => {
  console.error('Cleanup error:', err.message);
  process.exit(1);
});

