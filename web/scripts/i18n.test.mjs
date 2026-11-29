import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { describe, it } from 'node:test';

function flattenKeys(obj, prefix = '') {
  const keys = [];
  for (const [k, v] of Object.entries(obj)) {
    const full = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      keys.push(...flattenKeys(v, full));
    } else {
      keys.push([full, v]);
    }
  }
  return keys;
}

const localesDir = path.resolve('src', 'i18n', 'locales');
const en = JSON.parse(fs.readFileSync(path.join(localesDir, 'en.json'), 'utf8'));
const fr = JSON.parse(fs.readFileSync(path.join(localesDir, 'fr.json'), 'utf8'));
const ar = JSON.parse(fs.readFileSync(path.join(localesDir, 'ar.json'), 'utf8'));

describe('i18n locale parity', () => {
  it('en, fr, and ar have identical keys and non-empty strings', () => {
    const enEntries = flattenKeys(en);
    const frEntries = flattenKeys(fr);
    const arEntries = flattenKeys(ar);

    const enKeys = enEntries.map(([k]) => k).sort();
    const frKeys = frEntries.map(([k]) => k).sort();
    const arKeys = arEntries.map(([k]) => k).sort();

    assert.deepEqual(frKeys, enKeys, 'fr.json keys must match en.json');
    assert.deepEqual(arKeys, enKeys, 'ar.json keys must match en.json');

    for (const [k, v] of [...enEntries, ...frEntries, ...arEntries]) {
      assert.equal(typeof v, 'string', `${k} must be a string`);
      assert.ok(v.trim().length > 0, `${k} must not be empty`);
    }
  });
});

