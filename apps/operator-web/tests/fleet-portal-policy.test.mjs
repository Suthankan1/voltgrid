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

const policy = loadModule("lib/fleet-portal-policy.ts");

test("fleet finance and invented readiness stay disabled", () => {
  assert.equal(policy.FLEET_FINANCE_VIEW_MODE, "DISABLED");
  assert.equal(policy.mayShowFleetFinanceViews(), false);
  assert.equal(policy.mayInventVehicleReadiness(), false);
});

test("filters active fleet vehicles only", () => {
  const assignments = [
    { organizationId: "org-a", fleetId: "flt-1", vehicleId: "veh-1", effectiveTo: null },
    { organizationId: "org-a", fleetId: "flt-1", vehicleId: "veh-2", effectiveTo: "2026-01-01T00:00:00Z" },
    { organizationId: "org-a", fleetId: "flt-2", vehicleId: "veh-3", effectiveTo: null },
    { organizationId: "org-b", fleetId: "flt-1", vehicleId: "veh-9", effectiveTo: null },
  ];
  assert.deepEqual(policy.filterVehiclesForFleet(assignments, "org-a", "flt-1"), ["veh-1"]);
});

test("interpretFleetPortalStatus stays fail-closed for finance and readiness claims", () => {
  const honest = policy.interpretFleetPortalStatus({
    financeViewMode: "DISABLED",
    financeViewsEnabled: false,
    readinessClaimAllowed: false,
  });
  assert.equal(honest.financeViewsAllowed, false);
  assert.equal(honest.readinessClaimAllowed, false);
  assert.equal(honest.financeModeLabel, "DISABLED");

  const suspicious = policy.interpretFleetPortalStatus({
    financeViewMode: "ENABLED",
    financeViewsEnabled: true,
    readinessClaimAllowed: true,
  });
  assert.equal(suspicious.financeViewsAllowed, false);
  assert.equal(suspicious.readinessClaimAllowed, false);
  assert.equal(suspicious.financeModeLabel, "DISABLED");
  assert.match(suspicious.detail, /DISABLED/);
});
