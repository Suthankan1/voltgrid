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

const { buildReimbursementModel } = loadModule("lib/reimbursement-model.ts");

test("needs-fleet when status loads without fleetId", () => {
  const model = buildReimbursementModel({
    state: "live",
    status: {
      payoutMode: "DISABLED",
      payoutEnabled: false,
      accountingExportAllowed: true,
    },
    claims: [],
    fleetId: null,
  });
  assert.equal(model.availability, "needs-fleet");
  assert.equal(model.gate.payoutEnabled, false);
});

test("live claims keep payout disabled", () => {
  const model = buildReimbursementModel({
    state: "live",
    status: {
      payoutMode: "ENABLED",
      payoutEnabled: true,
      accountingExportAllowed: true,
    },
    fleetId: "flt-1",
    claims: [
      {
        id: "claim-1",
        organizationId: "org",
        fleetId: "flt-1",
        policyId: "pol-1",
        driverSubjectId: "drv-1",
        vehicleId: null,
        chargingType: "HOME",
        evidenceRef: "ev-1",
        sessionRef: null,
        energyWh: 12000,
        claimedMinor: 4500,
        approvedMinor: 4500,
        currency: "LKR",
        status: "APPROVED",
        reviewNote: null,
        payoutApplied: false,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T01:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.claimCount, 1);
  assert.equal(model.gate.payoutMode, "DISABLED");
  assert.equal(model.gate.payoutEnabled, false);
  assert.equal(model.items[0].exportEligible, true);
  assert.equal(model.items[0].payoutApplied, false);
});
