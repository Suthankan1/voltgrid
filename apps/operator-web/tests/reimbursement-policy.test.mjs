import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const srcDir = path.resolve(new URL("../src", import.meta.url).pathname);
const cache = new Map();

function resolveTs(absBaseWithoutExt) {
  for (const ext of [".ts", ".tsx"]) {
    const candidate = `${absBaseWithoutExt}${ext}`;
    if (statSync(candidate, { throwIfNoEntry: false })) return candidate;
  }
  throw new Error(`Unable to resolve ${absBaseWithoutExt}`);
}

function loadModule(relPath) {
  const absPath = path.resolve(srcDir, relPath);
  if (cache.has(absPath)) return cache.get(absPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/reimbursement-policy.ts");

test("reimbursement auto-payout stays disabled", () => {
  assert.equal(policy.REIMBURSEMENT_PAYOUT_MODE, "DISABLED");
  assert.equal(policy.mayAutoPayoutReimbursement(), false);
  assert.equal(policy.mayExportApprovedClaim("APPROVED"), true);
  assert.equal(policy.mayExportApprovedClaim("SUBMITTED"), false);
});

test("gate interpretation refuses enabled payout echoes", () => {
  const interpreted = policy.interpretReimbursementStatus({
    payoutMode: "ENABLED",
    payoutEnabled: true,
    accountingExportAllowed: true,
  });
  assert.equal(interpreted.payoutMode, "DISABLED");
  assert.equal(interpreted.payoutEnabled, false);
  assert.equal(interpreted.accountingExportAllowed, true);
  assert.match(interpreted.detail, /DISABLED/i);
});
