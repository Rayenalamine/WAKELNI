import fs from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';

/**
 * Playwright verification for Stage 5 i18n (EN / FR / AR with RTL).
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
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await ctx.newPage();

  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  const initialDir = await page.evaluate(() => document.documentElement.dir);
  record('Initial LTR direction (en)', initialDir === 'ltr', `dir=${initialDir}`);

  // Switch to French
  await page.getByRole('combobox').click();
  await page.getByRole('option', { name: 'Français' }).click();
  const frTextVisible = await page.getByRole('button', { name: 'Se connecter' }).isVisible();
  const frDir = await page.evaluate(() => document.documentElement.dir);
  record('French translation & LTR', frTextVisible && frDir === 'ltr', `dir=${frDir}`);

  // Switch to Arabic (RTL)
  await page.getByRole('combobox').click();
  await page.getByRole('option', { name: 'العربية' }).click();
  const arDir = await page.evaluate(() => document.documentElement.dir);
  const arLang = await page.evaluate(() => document.documentElement.lang);
  const arBtnVisible = await page.getByRole('button', { name: 'تسجيل الدخول' }).isVisible();
  const desktopOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record(
    'Arabic RTL layout (1280px)',
    arDir === 'rtl' && arLang === 'ar' && arBtnVisible && !desktopOverflow,
    `dir=${arDir}, lang=${arLang}, overflow=${desktopOverflow}`,
  );
  await page.screenshot({ path: path.join(OUT_DIR, 'stage5-login-ar-rtl-1280.png'), fullPage: true });
  await ctx.close();

  // Mobile 360px in Arabic RTL
  const mobileCtx = await browser.newContext({ viewport: { width: 360, height: 800 } });
  await mobileCtx.addInitScript(() => localStorage.setItem('wakelni-language', 'ar'));
  const mPage = await mobileCtx.newPage();
  await mPage.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  const mDir = await mPage.evaluate(() => document.documentElement.dir);
  const mOverflow = await mPage.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth,
  );
  record('Arabic RTL layout (360px)', mDir === 'rtl' && !mOverflow, `dir=${mDir}, overflow=${mOverflow}`);
  await mPage.screenshot({ path: path.join(OUT_DIR, 'stage5-login-ar-rtl-360.png'), fullPage: true });
  await mobileCtx.close();
} finally {
  await browser.close();
}

console.log('\n=== Stage 5 i18n & RTL Playwright Verification ===');
console.table(results);

if (results.some((r) => r.Status === 'FAIL')) {
  process.exitCode = 1;
}

