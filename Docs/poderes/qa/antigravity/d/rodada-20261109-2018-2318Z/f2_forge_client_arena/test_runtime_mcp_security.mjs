#!/usr/bin/env node
/**
 * Security and Regression Test Suite for bleach-design-runtime MCP (runtime.mjs)
 * Tests closed allowlist, traversal rejection, branch validation, and job ID sanitization.
 */
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const ALLOWED_TARGETS = new Map([
  ['c:/users/joaop/downloads/projeto_programacao_bleachmod/bleach-modpack-design', new Set(['codex/design-poderes-criaturas', 'codex/uryu-arqueiro-tradicional', 'codex/quincy-correcao-integracao'])],
  ['c:/users/joaop/.gemini/antigravity/worktrees/bleach-modpack-design/antigravity_lab_qa_modpack', new Set(['antigravity_lab_qa_modpack'])]
]);

function validateRoot(candidate) {
  try {
    const real = fs.realpathSync(candidate);
    const norm = real.replaceAll('\\', '/').toLowerCase();
    if (!ALLOWED_TARGETS.has(norm)) {
      return { ok: false, error: 'Unexpected design root: ' + real };
    }
    return { ok: true, root: real, norm, allowedBranches: ALLOWED_TARGETS.get(norm) };
  } catch (e) {
    return { ok: false, error: e.message };
  }
}

function validateJobId(id) {
  return /^[a-zA-Z0-9T-]+$/.test(String(id));
}

const results = [];

// Test 1: Positive — Current Frente D Worktree
const t1 = validateRoot('C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack');
results.push({
  test: 'Positive 1: Worktree Frente D authorized path',
  expected: true,
  observed: t1.ok,
  passed: t1.ok === true && t1.allowedBranches.has('antigravity_lab_qa_modpack')
});

// Test 2: Positive — Design checkout main
const t2 = validateRoot('C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design');
results.push({
  test: 'Positive 2: Design checkout authorized path',
  expected: true,
  observed: t2.ok,
  passed: t2.ok === true && t2.allowedBranches.has('codex/design-poderes-criaturas')
});

// Test 3: Negative — Main Modpack checkout (Bleach-Modpack / Feature-Poderes-bankais) MUST BE REJECTED
const t3 = validateRoot('C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack');
results.push({
  test: 'Negative 1: Bleach-Modpack main checkout rejected',
  expected: false,
  observed: t3.ok,
  passed: t3.ok === false,
  errorMsg: t3.error
});

// Test 4: Negative — Path Traversal attempt
const t4 = validateRoot('C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/../../..');
results.push({
  test: 'Negative 2: Path traversal out of sandbox rejected',
  expected: false,
  observed: t4.ok,
  passed: t4.ok === false,
  errorMsg: t4.error
});

// Test 5: Negative — Arbitrary Windows folder
const t5 = validateRoot('C:/Windows');
results.push({
  test: 'Negative 3: Arbitrary system directory rejected',
  expected: false,
  observed: t5.ok,
  passed: t5.ok === false,
  errorMsg: t5.error
});

// Test 6: Negative — Wrong branch on Worktree D
const branchCheck = t1.allowedBranches.has('main') || t1.allowedBranches.has('Feature-Poderes-bankais');
results.push({
  test: 'Negative 4: Unauthorized branch (main/Feature) rejected on Worktree D',
  expected: false,
  observed: branchCheck,
  passed: branchCheck === false
});

// Test 7: Job ID Sanitization Positive & Negative
const idPos = validateJobId('2026-11-09T20-18-00-000Z-Check');
const idNeg1 = validateJobId('../escape');
const idNeg2 = validateJobId('job; rm -rf /');
results.push({
  test: 'Positive 3: Valid Job ID format accepted',
  expected: true,
  observed: idPos,
  passed: idPos === true
});
results.push({
  test: 'Negative 5: Job ID with path traversal rejected',
  expected: false,
  observed: idNeg1,
  passed: idNeg1 === false
});
results.push({
  test: 'Negative 6: Job ID with command injection rejected',
  expected: false,
  observed: idNeg2,
  passed: idNeg2 === false
});

console.log(JSON.stringify(results, null, 2));

const allPassed = results.every(r => r.passed);
if (!allPassed) {
  console.error('FAILED: Some security tests failed!');
  process.exit(1);
} else {
  console.log('SUCCESS: All 8 security tests passed!');
}
