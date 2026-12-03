import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {
  createSessionToken,
  hashPassword,
  validatePassword,
  validateUsername,
  verifyPassword,
  verifySessionToken,
} from './auth';
import { JoghdStore } from './store';

test('username and password validation + scrypt verification', () => {
  assert.equal(validateUsername('Ali_99').ok, true);
  assert.equal(validateUsername('Ali_99').normalized, 'ali_99');
  assert.equal(validateUsername('ab').ok, false);
  assert.equal(validateUsername('bad user!').ok, false);

  assert.equal(validatePassword('12345').ok, false);
  assert.equal(validatePassword('Secret123').ok, true);

  const rec = hashPassword('Secret123');
  assert.equal(verifyPassword('Secret123', rec), true);
  assert.equal(verifyPassword('WrongPass', rec), false);

  const token = createSessionToken('usr_1', 'ses_1');
  const verified = verifySessionToken(token);
  assert.equal(verified?.uid, 'usr_1');
  assert.equal(verified?.sid, 'ses_1');
  assert.equal(verifySessionToken(`${token}tampered`), null);
});

test('JoghdStore creates completely empty per-user workspaces with strict isolation', () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'joghd-test-'));
  const dbPath = path.join(tmpDir, 'store.json');

  try {
    const store = new JoghdStore(dbPath);

    // Register user 1
    const reg1 = store.registerUser('sara_m', 'MyPass123', 'سارا');
    assert.equal(reg1.workspace.profile.name, 'سارا');
    assert.equal(reg1.workspace.profile.username, 'sara_m');
    assert.equal(reg1.workspace.categories.length, 0);
    assert.equal(reg1.workspace.expenses.length, 0);
    assert.equal(reg1.workspace.activities.length, 0);
    assert.equal(reg1.workspace.profile.card, '');
    assert.equal(reg1.workspace.profile.monthlyBudget, 0);

    // Duplicate username rejected (case-insensitive)
    assert.throws(() => store.registerUser('SARA_M', 'OtherPass99', 'سارا ۲'), /USERNAME_EXISTS/);

    // Wrong password rejected
    assert.equal(store.authenticateUser('sara_m', 'WrongPass'), null);

    // Correct password succeeds and persists across reloads
    const login1 = store.authenticateUser('sara_m', 'MyPass123');
    assert.ok(login1);
    assert.equal(login1.user.id, reg1.user.id);

    // Update user 1 workspace and ensure user 2 sees an empty workspace
    store.updateWorkspace(reg1.user.id, (ws) => ({
      ...ws,
      profile: { ...ws.profile, monthlyBudget: 15_000_000 },
    }));

    const reg2 = store.registerUser('reza_k', 'RezaPass99', 'رضا');
    assert.equal(reg2.workspace.profile.monthlyBudget, 0);
    assert.equal(reg2.workspace.categories.length, 0);

    // Reload from disk verifies persistence
    const reloaded = new JoghdStore(dbPath);
    assert.equal(reloaded.getWorkspace(reg1.user.id)?.profile.monthlyBudget, 15_000_000);
    assert.equal(reloaded.getWorkspace(reg2.user.id)?.profile.monthlyBudget, 0);

    // Password change works
    assert.equal(reloaded.changePassword(reg1.user.id, 'WrongOld', 'NewPass123'), false);
    assert.equal(reloaded.changePassword(reg1.user.id, 'MyPass123', 'NewPass123'), true);
    assert.equal(reloaded.authenticateUser('sara_m', 'MyPass123'), null);
    assert.ok(reloaded.authenticateUser('sara_m', 'NewPass123'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
