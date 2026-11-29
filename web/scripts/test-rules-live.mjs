import crypto from 'node:crypto';
import { spawnSync } from 'node:child_process';

/**
 * Live Firestore security rules verification script for Stage 1 (users collection).
 * Tests positive and negative access patterns via REST APIs using a temporary user,
 * then cleans up both the Auth user and Firestore document.
 * Never prints API keys, tokens, or passwords.
 */

process.loadEnvFile('.env');

const apiKey = process.env.VITE_FIREBASE_API_KEY?.trim();
const projectId = process.env.VITE_FIREBASE_PROJECT_ID?.trim();

if (!apiKey || !projectId) {
  console.error('Missing VITE_FIREBASE_API_KEY or VITE_FIREBASE_PROJECT_ID in web/.env');
  process.exit(1);
}

const firestoreBase = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
  projectId,
)}/databases/(default)/documents`;

const results = [];

function record(test, expected, actual, passed) {
  results.push({
    Test: test,
    Expected: expected,
    Actual: actual,
    Status: passed ? 'PASS' : 'FAIL',
  });
}

async function firestoreRequest(path, method, idToken, body) {
  const headers = { 'Content-Type': 'application/json' };
  if (idToken) {
    headers.Authorization = `Bearer ${idToken}`;
  }
  const res = await fetch(`${firestoreBase}${path}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  return res.status;
}

async function main() {
  const testEmail = `wakelni-rules-${Date.now()}@example.com`;
  const testPassword = `Wakelni!${crypto.randomUUID()}`;
  let idToken = null;
  let uid = null;
  let createdUserDoc = false;

  try {
    // 1. Create temporary test user via Identity Toolkit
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
      throw new Error(`Failed to create temporary test user (HTTP ${signUpRes.status})`);
    }
    idToken = signUpData.idToken;
    uid = signUpData.localId;

    // (a) Unauthenticated read is denied
    const sA = await firestoreRequest('/users/probe', 'GET', null);
    record('(a) Unauthenticated read', '403', String(sA), sA === 403);

    // (b) Test user can create own document with role CLIENT and suspended = false
    const sB = await firestoreRequest(`/users/${uid}?currentDocument.exists=false`, 'PATCH', idToken, {
      fields: {
        name: { stringValue: 'Rules Test Client' },
        email: { stringValue: testEmail },
        role: { stringValue: 'CLIENT' },
        suspended: { booleanValue: false },
      },
    });
    if (sB === 200) createdUserDoc = true;
    record('(b) Self-create CLIENT doc', '200', String(sB), sB === 200);

    // (c) Same user changing their role to SUPER_ADMIN is denied
    const sC = await firestoreRequest(`/users/${uid}?updateMask.fieldPaths=role`, 'PATCH', idToken, {
      fields: {
        role: { stringValue: 'SUPER_ADMIN' },
      },
    });
    record('(c) Self-upgrade role to SUPER_ADMIN', '403', String(sC), sC === 403);

    // (d) Same user creating a document with role SUPER_ADMIN is denied
    const sD = await firestoreRequest(
      `/users/${uid}_admin?currentDocument.exists=false`,
      'PATCH',
      idToken,
      {
        fields: {
          name: { stringValue: 'Fake Admin' },
          email: { stringValue: testEmail },
          role: { stringValue: 'SUPER_ADMIN' },
          suspended: { booleanValue: false },
        },
      },
    );
    record('(d) Create doc with role SUPER_ADMIN', '403', String(sD), sD === 403);

    // (e) Same user reading another user's document is denied
    const sE = await firestoreRequest('/users/someone_else_uid', 'GET', idToken);
    record('(e) Read another user doc', '403', String(sE), sE === 403);
  } finally {
    // Cleanup temporary Firestore document using Firebase CLI (owner login)
    if (createdUserDoc && uid) {
      const delDoc = spawnSync(
        'firebase',
        ['firestore:delete', `users/${uid}`, '--force', '--project', projectId],
        { shell: true, encoding: 'utf8' },
      );
      record(
        'Cleanup: delete test doc',
        'exit 0',
        `exit ${delDoc.status}`,
        delDoc.status === 0,
      );
    }

    // Cleanup temporary Auth user
    if (idToken) {
      const delAuth = await fetch(
        `https://identitytoolkit.googleapis.com/v1/accounts:delete?key=${encodeURIComponent(apiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ idToken }),
        },
      );
      record(
        'Cleanup: delete test Auth user',
        '200',
        String(delAuth.status),
        delAuth.ok,
      );
    }
  }

  console.log('\n=== Wakelni Live Security Rules Test (Stage 1) ===');
  console.table(results);

  const anyFailed = results.some((r) => r.Status === 'FAIL');
  if (anyFailed) {
    process.exitCode = 1;
  }
}

main().catch((err) => {
  console.error('Test script error:', err.message);
  process.exit(1);
});

