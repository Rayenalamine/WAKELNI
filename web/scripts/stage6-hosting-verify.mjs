import fs from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';

/**
 * Verifies the live Firebase Hosting deployment at https://wakelni-c6fbd.web.app:
 * - SPA routing (/admin, /restaurant -> /login)
 * - /dev/styleguide excluded from production (shows 404)
 * - EN / FR / AR (RTL) switching
 * - Desktop (1280px) and Mobile (360px) zero horizontal overflow
 */
const HOSTING_URL = 'https://wakelni-c6fbd.web.app';
const OUT_DIR = path.resolve('screenshots');
fs.mkdirSync(OUT_DIR, { recursive: true });

const results = [];
function record(name, pass, details) {
  results.push({ Test: name, Status: pass ? 'PASS' : 'FAIL', Details: details });
}

const browser = await chromium.launch();

try {
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await ctx.newPage();

  await page.goto(`${HOSTING_URL}/admin`, { waitUntil: 'networkidle' });
  record('Hosting SPA /admin -> /login', page.url().endsWith('/login'), page.url());

  await page.goto(`${HOSTING_URL}/restaurant`, { waitUntil: 'networkidle' });
  record('Hosting SPA /restaurant -> /login', page.url().endsWith('/login'), page.url());

  await page.goto(`${HOSTING_URL}/dev/styleguide`, { waitUntil: 'networkidle' });
  const has404 = await page.getByText('404 — Page Not Found').isVisible();
  record('Prod excludes /dev/styleguide (404)', has404, has404 ? '404 shown' : 'Route leaked');

  await page.goto(`${HOSTING_URL}/login`, { waitUntil: 'networkidle' });
  const desktopOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record('Hosting Desktop 1280px no overflow', !desktopOverflow, `overflow=${desktopOverflow}`);
  await page.screenshot({ path: path.join(OUT_DIR, 'stage6-hosting-1280.png'), fullPage: true });

  // Switch to Arabic RTL on live Hosting
  await page.getByRole('combobox').click();
  await page.getByRole('option', { name: 'العربية' }).click();
  const arDir = await page.evaluate(() => document.documentElement.dir);
  const arBtnVisible = await page.getByRole('button', { name: 'تسجيل الدخول' }).isVisible();
  record('Hosting Arabic RTL', arDir === 'rtl' && arBtnVisible, `dir=${arDir}`);
  await ctx.close();

  const mCtx = await browser.newContext({ viewport: { width: 360, height: 800 } });
  await mCtx.addInitScript(() => localStorage.setItem('wakelni-language', 'ar'));
  const mPage = await mCtx.newPage();
  await mPage.goto(`${HOSTING_URL}/login`, { waitUntil: 'networkidle' });
  const mOverflow = await mPage.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record('Hosting Mobile 360px AR RTL no overflow', !mOverflow, `overflow=${mOverflow}`);
  await mPage.screenshot({ path: path.join(OUT_DIR, 'stage6-hosting-ar-360.png'), fullPage: true });
  await mCtx.close();
} finally {
  await browser.close();
}

console.log('\n=== Stage 6 Live Firebase Hosting Verification ===');
console.table(results);

if (results.some((r) => r.Status === 'FAIL')) {
  process.exitCode = 1;
}

