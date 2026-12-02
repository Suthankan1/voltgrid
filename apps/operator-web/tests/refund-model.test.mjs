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
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      const cleaned = id.replace(/\.tsx?$/, "");
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), cleaned))),
      );
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(
    mod.exports,
    localRequire,
    mod,
  );
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { buildRefundModel } = loadModule("lib/refund-model.ts");

test("status-only live snapshot keeps payout disabled", () => {
  const model = buildRefundModel({
    state: "live",
    status: { providerPayoutStatus: "DISABLED", providerPayoutEnabled: false },
    receiptId: null,
    requests: [],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.gate.providerPayoutEnabled, false);
  assert.equal(model.requestCount, null);
});

test("receipt probe empty stays empty with payout disabled", () => {
  const model = buildRefundModel({
    state: "live",
    status: { providerPayoutStatus: "ENABLED", providerPayoutEnabled: true },
    receiptId: "rcpt-1",
    requests: [],
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.gate.providerPayoutStatus, "DISABLED");
  assert.equal(model.requestCount, 0);
});

test("request rows ignore fundsTransferred echoes", () => {
  const model = buildRefundModel({
    state: "live",
    status: { providerPayoutStatus: "DISABLED", providerPayoutEnabled: false },
    receiptId: "rcpt-1",
    requests: [
      {
        id: "r1",
        organizationId: "org",
        receiptId: "rcpt-1",
        stationId: "st",
        transactionId: "tx",
        amountLkr: 12.5,
        currency: "LKR",
        status: "APPROVED_LOCAL",
        reasonCode: "OVERCHARGE",
        providerPayoutStatus: "LIVE",
        ledgerGroupId: null,
        createdAt: "t",
        createdBy: "u",
        fundsTransferred: true,
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.items[0].fundsTransferredHonest, false);
  assert.equal(model.items[0].fundsTransferredClaim, true);
  assert.equal(model.items[0].providerPayoutStatus, "DISABLED");
});
