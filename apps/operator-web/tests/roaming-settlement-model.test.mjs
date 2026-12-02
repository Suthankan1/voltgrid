import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);
const cache = new Map();

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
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
  const localRequire = (id) => {
    if (id === "./auth" || id === "./auth.ts") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      if (target.endsWith(".mjs")) return require(target);
      return loadTs(path.relative(libDir, `${target}.ts`));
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

const policy = loadTs("roaming-settlement-policy.ts");
const { parseRoamingCdrReconcileRecord, parseRoamingSettlementStatus } = loadTs(
  "roaming-settlement-api.ts",
);
const { buildRoamingSettlementModel } = loadTs("roaming-settlement-model.ts");

const sampleRecord = {
  id: "rec-1",
  organizationId: "org_a",
  partnerPartyId: "partner-1",
  cdrId: "cdr-1",
  tariffVersionId: "tv-1",
  expectedAmountLkr: "100.00",
  partnerAmountLkr: "100.00",
  status: "MATCHED_SANDBOX",
  liveSettlementAuthorized: false,
  note: "sandbox match",
  version: 1,
  createdAt: "2026-12-02T06:00:00Z",
  updatedAt: "2026-12-02T06:00:00Z",
};

test("live partner settlement and payout stay disabled", () => {
  assert.equal(policy.ROAMING_SETTLEMENT_MODE, "DISABLED");
  assert.equal(policy.maySettleLiveWithPartner(), false);
  assert.equal(policy.mayExportOrPayPartner(), false);
});

test("interpretRoamingSettlementStatus stays fail-closed", () => {
  const suspicious = policy.interpretRoamingSettlementStatus({
    settlementMode: "ENABLED",
    exportMode: "ENABLED",
    liveSettlementAllowed: true,
    partnerExportOrPayoutAllowed: true,
    sandboxReconcileAllowed: true,
  });
  assert.equal(suspicious.liveSettlementAllowed, false);
  assert.equal(suspicious.partnerExportOrPayoutAllowed, false);
  assert.equal(suspicious.settlementModeLabel, "DISABLED");
  assert.equal(suspicious.sandboxReconcileAllowed, true);
});

test("parsers and model withhold live settlement claims", () => {
  assert.equal(parseRoamingSettlementStatus(null), null);
  assert.equal(parseRoamingCdrReconcileRecord({ ...sampleRecord, status: "BOGUS" }), null);
  assert.ok(parseRoamingCdrReconcileRecord(sampleRecord));
  const live = buildRoamingSettlementModel({
    state: "live",
    status: {
      settlementMode: "DISABLED",
      exportMode: "DISABLED",
      liveSettlementAllowed: false,
      partnerExportOrPayoutAllowed: false,
      sandboxReconcileAllowed: true,
    },
    records: [{ ...sampleRecord, liveSettlementAuthorized: true }],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.items[0].liveSettlementAuthorized, false);
  assert.equal(live.items[0].liveClaimHonest, false);
});
