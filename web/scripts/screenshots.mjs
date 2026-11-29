import fs from 'node:fs';
import path from 'node:path';
import { chromium } from 'playwright';

/**
 * Captures screenshots of /login and /dev/styleguide in light and dark modes
 * at 360px (mobile) and 1280px (desktop), and checks for horizontal overflow.
 */
const BASE_URL = 'http://localhost:5173';
const OUT_DIR = path.resolve('screenshots');

fs.mkdirSync(OUT_DIR, { recursive: true });

const targets = [
  { name: 'login', path: '/login' },
  { name: 'styleguide', path: '/dev/styleguide' },
];

const viewports = [
  { label: '360', width: 360, height: 800 },
  { label: '1280', width: 1280, height: 800 },
];

const modes = ['light', 'dark'];

const browser = await chromium.launch();
const overflowIssues = [];

try {
  for (const mode of modes) {
    for (const vp of viewports) {
      const context = await browser.newContext({
        viewport: { width: vp.width, height: vp.height },
      });
      await context.addInitScript((m) => {
        localStorage.setItem('wakelni-theme-mode', m);
      }, mode);

      const page = await context.newPage();

      for (const target of targets) {
        await page.goto(`${BASE_URL}${target.path}`, { waitUntil: 'networkidle' });
        await page.waitForTimeout(300);

        const hasOverflow = await page.evaluate(
          () => document.documentElement.scrollWidth > window.innerWidth,
        );
        if (hasOverflow) {
          overflowIssues.push(`${target.name}-${mode}-${vp.label}`);
        }

        const filePath = path.join(OUT_DIR, `${target.name}-${mode}-${vp.label}.png`);
        await page.screenshot({ path: filePath, fullPage: true });
        console.log(`Saved ${filePath} (overflow=${hasOverflow})`);
      }

      await context.close();
    }
  }
} finally {
  await browser.close();
}

if (overflowIssues.length > 0) {
  console.error('Horizontal overflow detected on:', overflowIssues.join(', '));
  process.exitCode = 1;
}

