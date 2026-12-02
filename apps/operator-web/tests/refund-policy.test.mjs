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
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/refund-policy.ts");

test("refund provider payout stays disabled", () => {
  assert.equal(policy.REFUND_PROVIDER_PAYOUT_MODE, "DISABLED");
  assert.equal(policy.mayTransferProviderFunds(), false);
  assert.equal(policy.mayEnableProviderPayout(), false);
});

test("gate interpretation refuses enabled payout echoes", () => {
  const interpreted = policy.interpretRefundProviderStatus({
    providerPayoutStatus: "ENABLED",
    providerPayoutEnabled: true,
  });
  assert.equal(interpreted.providerPayoutStatus, "DISABLED");
  assert.equal(interpreted.providerPayoutEnabled, false);
  assert.equal(interpreted.fundsTransferAllowed, false);
  assert.match(interpreted.detail, /DISABLED/i);
});

test("normalizeRefundRequest clears fundsTransferred claims", () => {
  const row = policy.normalizeRefundRequest({
    id: "r1",
    organizationId: "org",
    receiptId: "rcpt",
    stationId: "st",
    transactionId: "tx",
    amountLkr: 10,
    currency: "LKR",
    status: "APPROVED_LOCAL",
    reasonCode: "OVERCHARGE",
    providerPayoutStatus: "LIVE",
    ledgerGroupId: null,
    createdAt: "t",
    createdBy: "u",
    fundsTransferred: true,
  });
  assert.equal(row.providerPayoutStatus, "DISABLED");
  assert.equal(row.fundsTransferred, false);
});
