import fs from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';

/**
 * Stage 3 Playwright verification script.
 * Tests reachable browser flows on http://localhost:5173:
 * - Unauthenticated redirects (/admin -> /login, /restaurant -> /login)
 * - 404 NotFound page (/non-existent-route)
 * - Login form validation, show/hide password toggle, Forgot Password dialog
 * - Desktop (1280x800) and Mobile (360x800) layout & zero horizontal overflow
 */
const BASE_URL = 'http://localhost:5173';
const OUT_DIR = path.resolve('screenshots');
fs.mkdirSync(OUT_DIR, { recursive: true });

const results = [];
function record(name, pass, details) {
  results.push({ Test: name, Status: pass ? 'PASS' : 'FAIL', Details: details });
}

const browser = await chromium.launch();

try {
  // Desktop 1280x800
  const desktopCtx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await desktopCtx.newPage();

  // 1. Unauthenticated /admin redirects to /login
  await page.goto(`${BASE_URL}/admin`, { waitUntil: 'networkidle' });
  record('Unauthenticated /admin -> /login', page.url().endsWith('/login'), page.url());

  // 2. Unauthenticated /restaurant redirects to /login
  await page.goto(`${BASE_URL}/restaurant`, { waitUntil: 'networkidle' });
  record('Unauthenticated /restaurant -> /login', page.url().endsWith('/login'), page.url());

  // 3. 404 NotFound page
  await page.goto(`${BASE_URL}/does-not-exist`, { waitUntil: 'networkidle' });
  const has404 = await page.getByText('404 — Page Not Found').isVisible();
  record('404 NotFound page', has404, has404 ? '404 heading visible' : 'Missing 404 heading');

  // 4. Login validation + show/hide password + Forgot Password dialog
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  await page.getByRole('button', { name: 'Sign In' }).click();
  const validationVisible = await page.getByText('Please enter a valid email address.').isVisible();
  record('Login email validation', validationVisible, 'Empty email rejected');

  const pwdInput = page.getByRole('textbox', { name: 'Password' });
  await pwdInput.fill('Secret123');
  await page.getByRole('button', { name: 'Show password' }).click();
  const inputType = await pwdInput.getAttribute('type');
  record('Password show/hide toggle', inputType === 'text', `type=${inputType}`);

  await page.getByRole('button', { name: 'Forgot password?' }).click();
  const dialogVisible = await page.getByRole('heading', { name: 'Reset Password' }).isVisible();
  record('Forgot password dialog', dialogVisible, 'Reset Password dialog opened');
  await page.getByRole('button', { name: 'Close' }).click();

  const desktopOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record('Desktop 1280px no overflow', !desktopOverflow, `overflow=${desktopOverflow}`);
  await page.screenshot({ path: path.join(OUT_DIR, 'stage3-login-1280.png'), fullPage: true });
  await desktopCtx.close();

  // Mobile 360x800
  const mobileCtx = await browser.newContext({ viewport: { width: 360, height: 800 } });
  const mPage = await mobileCtx.newPage();
  await mPage.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  const mobileOverflow = await mPage.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record('Mobile 360px no overflow', !mobileOverflow, `overflow=${mobileOverflow}`);
  await mPage.screenshot({ path: path.join(OUT_DIR, 'stage3-login-360.png'), fullPage: true });
  await mobileCtx.close();
} finally {
  await browser.close();
}

console.log('\n=== Stage 3 Playwright Browser Verification ===');
console.table(results);

if (results.some((r) => r.Status === 'FAIL')) {
  process.exitCode = 1;
}
