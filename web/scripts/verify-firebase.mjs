import crypto from 'node:crypto';

/**
 * Automated Firebase verification script for Wakelni (Stage F).
 * Uses Node's built-in fetch and process.loadEnvFile('.env') with zero extra dependencies.
 * Never prints API keys, tokens, passwords, or .env values.
 */

// Load environment variables from web/.env into process.env
process.loadEnvFile('.env');

const apiKey = process.env.VITE_FIREBASE_API_KEY?.trim();
const authDomain = process.env.VITE_FIREBASE_AUTH_DOMAIN?.trim();
const projectId = process.env.VITE_FIREBASE_PROJECT_ID?.trim();

const results = [];

function record(check, status, details) {
  results.push({ Check: check, Status: status, Details: details });
}

async function runEnvCheck() {
  const required = [
    'VITE_FIREBASE_API_KEY',
    'VITE_FIREBASE_AUTH_DOMAIN',
    'VITE_FIREBASE_PROJECT_ID',
    'VITE_FIREBASE_STORAGE_BUCKET',
    'VITE_FIREBASE_MESSAGING_SENDER_ID',
    'VITE_FIREBASE_APP_ID',
  ];

  const missing = required.filter((key) => !process.env[key]?.trim());
  if (missing.length > 0) {
    record('Env Variables', 'FAIL', `Missing: ${missing.join(', ')}`);
    return false;
  }

  const consistent = authDomain === `${projectId}.firebaseapp.com`;
  if (!consistent) {
    record('Env Variables', 'FAIL', 'authDomain does not match projectId');
    return false;
  }

  record('Env Variables', 'PASS', 'All 6 VITE_FIREBASE_* vars set; authDomain matches projectId');
  return true;
}

async function runAuthCheck() {
  if (!apiKey) {
    record('Auth (Email/Password)', 'FAIL', 'VITE_FIREBASE_API_KEY is missing');
    return false;
  }

  const testEmail = `wakelni-verify-${Date.now()}@example.com`;
  const testPassword = `Wakelni!${crypto.randomUUID()}`;
  let idToken = null;

  try {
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

    if (signUpRes.ok && signUpData.idToken) {
      idToken = signUpData.idToken;
      record('Auth (Email/Password)', 'PASS', 'Email/Password sign-in is enabled (test user created)');
      return true;
    }

    const errMsg = signUpData?.error?.message || `HTTP ${signUpRes.status}`;
    if (errMsg.includes('OPERATION_NOT_ALLOWED')) {
      record('Auth (Email/Password)', 'FAIL', 'Email/Password sign-in is NOT enabled');
    } else {
      record('Auth (Email/Password)', 'FAIL', `Sign-up failed: ${errMsg}`);
    }
    return false;
  } catch (err) {
    record('Auth (Email/Password)', 'FAIL', `Request error: ${err.message}`);
    return false;
  } finally {
    if (idToken) {
      try {
        const delRes = await fetch(
          `https://identitytoolkit.googleapis.com/v1/accounts:delete?key=${encodeURIComponent(apiKey)}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ idToken }),
          },
        );
        if (delRes.ok) {
          record('Auth Cleanup', 'PASS', 'Temporary test user deleted');
        } else {
          record('Auth Cleanup', 'FAIL', `Could not delete test user (HTTP ${delRes.status})`);
        }
      } catch (cleanupErr) {
        record('Auth Cleanup', 'FAIL', `Cleanup error: ${cleanupErr.message}`);
      }
    }
  }
}

async function runFirestoreCheck() {
  if (!projectId) {
    record('Firestore (Locked)', 'FAIL', 'VITE_FIREBASE_PROJECT_ID is missing');
    return false;
  }

  try {
    const url = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
      projectId,
    )}/databases/(default)/documents/users/probe`;

    const res = await fetch(url, { method: 'GET' });
    const text = await res.text();
    let parsed = null;
    try {
      parsed = JSON.parse(text);
    } catch {
      // Ignore non-JSON response body
    }

    const errStatus = parsed?.error?.status || '';
    const errMessage = parsed?.error?.message || text || `HTTP ${res.status}`;

    if (res.status === 403 && errStatus === 'PERMISSION_DENIED') {
      record('Firestore (Locked)', 'PASS', 'HTTP 403 PERMISSION_DENIED: database exists and is locked');
      return true;
    }

    if (res.status === 404 || errMessage.includes('database (default) does not exist')) {
      record('Firestore (Locked)', 'FAIL', 'Firestore database (default) was not created');
      return false;
    }

    if (res.status === 200) {
      record('Firestore (Locked)', 'FAIL', 'HTTP 200: Firestore rules are OPEN (dangerous)');
      return false;
    }

    record('Firestore (Locked)', 'FAIL', `HTTP ${res.status}: ${errMessage}`);
    return false;
  } catch (err) {
    record('Firestore (Locked)', 'FAIL', `Request error: ${err.message}`);
    return false;
  }
}

async function main() {
  const envOk = await runEnvCheck();
  const authOk = await runAuthCheck();
  const firestoreOk = await runFirestoreCheck();

  console.log('\n=== Wakelni Firebase Verification Report ===');
  console.table(results);

  const allPassed = envOk && authOk && firestoreOk;
  if (!allPassed) {
    process.exitCode = 1;
  }
}

main();

