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
      if (target.endsWith(".mjs")) {
        return require(target);
      }
      return loadTs(path.relative(libDir, `${target}.ts`));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { parseFleetPortalStatus, parseFleetRecord } = loadTs("fleet-portal-api.ts");
const { buildFleetPortalModel } = loadTs("fleet-portal-model.ts");

test("fleet portal parsers reject malformed payloads", () => {
  assert.equal(parseFleetPortalStatus(null), null);
  assert.equal(parseFleetRecord({ id: "flt-1" }), null);
  assert.ok(
    parseFleetPortalStatus({
      financeViewMode: "DISABLED",
      financeViewsEnabled: false,
      readinessClaimAllowed: false,
    }),
  );
});

test("buildFleetPortalModel distinguishes unavailable, empty, and live", () => {
  const unavailable = buildFleetPortalModel({
    state: "unavailable",
    message: "Station API is not configured.",
  });
  assert.equal(unavailable.availability, "unavailable");
  assert.equal(unavailable.fleetCount, null);

  const empty = buildFleetPortalModel({
    state: "live",
    portalStatus: {
      financeViewMode: "DISABLED",
      financeViewsEnabled: false,
      readinessClaimAllowed: false,
    },
    fleets: [],
  });
  assert.equal(empty.availability, "empty");
  assert.equal(empty.fleetCount, 0);

  const live = buildFleetPortalModel({
    state: "live",
    portalStatus: {
      financeViewMode: "DISABLED",
      financeViewsEnabled: false,
      readinessClaimAllowed: false,
    },
    fleets: [
      {
        id: "flt-1",
        organizationId: "org_a",
        name: "Colombo Depot",
        status: "ACTIVE",
        createdAt: "2026-12-01T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.fleetCount, 1);
  assert.equal(live.items[0].name, "Colombo Depot");
  assert.equal(live.portalGate.financeViewsAllowed, false);
});
