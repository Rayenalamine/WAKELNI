import fs from 'node:fs';
import path from 'node:path';

/**
 * Checks WCAG 2.1 AA contrast (>= 4.5:1 for normal text) across all
 * text/background pairs and order status chips in design/tokens.json.
 */
const tokensPath = path.resolve('..', 'design', 'tokens.json');
const tokens = JSON.parse(fs.readFileSync(tokensPath, 'utf8'));

function hexToRgb(hex) {
  const clean = hex.replace('#', '');
  const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean;
  const num = parseInt(full, 16);
  return [(num >> 16) & 255, (num >> 8) & 255, num & 255];
}

function relativeLuminance(hex) {
  const [r, g, b] = hexToRgb(hex).map((v) => {
    const s = v / 255;
    return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contrastRatio(fg, bg) {
  const l1 = relativeLuminance(fg);
  const l2 = relativeLuminance(bg);
  const lighter = Math.max(l1, l2);
  const darker = Math.min(l1, l2);
  return (lighter + 0.05) / (darker + 0.05);
}

const rows = [];

function check(mode, pair, fg, bg) {
  const ratio = contrastRatio(fg, bg);
  const pass = ratio >= 4.5;
  rows.push({
    Mode: mode,
    Pair: pair,
    Ratio: `${ratio.toFixed(2)}:1`,
    Status: pass ? 'PASS' : 'FAIL',
  });
}

for (const mode of ['light', 'dark']) {
  const c = tokens.colors[mode];
  check(mode, 'textPrimary / background', c.textPrimary, c.background);
  check(mode, 'textPrimary / surface', c.textPrimary, c.surface);
  check(mode, 'textPrimary / surfaceVariant', c.textPrimary, c.surfaceVariant);
  check(mode, 'textSecondary / background', c.textSecondary, c.background);
  check(mode, 'textSecondary / surface', c.textSecondary, c.surface);
  check(mode, 'textSecondary / surfaceVariant', c.textSecondary, c.surfaceVariant);
  check(mode, 'onPrimary / primary', c.onPrimary, c.primary);
  check(mode, 'onSecondary / secondary', c.onSecondary, c.secondary);
  check(mode, 'onAccent / accent', c.onAccent, c.accent);
  check(mode, 'error / surface', c.error, c.surface);
  check(mode, 'success / surface', c.success, c.surface);

  for (const [status, val] of Object.entries(tokens.orderStatus[mode])) {
    check(mode, `status.${status}`, val.text, val.bg);
  }
}

console.log('\n=== Wakelni Design Tokens WCAG AA Contrast Check (>= 4.5:1) ===');
console.table(rows);

const failed = rows.filter((r) => r.Status === 'FAIL');
if (failed.length > 0) {
  console.error(`\n${failed.length} pair(s) failed WCAG AA contrast!`);
  process.exit(1);
}

