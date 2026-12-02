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

const { buildSmartChargingModel } = loadModule("lib/smart-charging-model.ts");

test("needs-site when status loads without siteId", () => {
  const model = buildSmartChargingModel({
    state: "live",
    status: {
      dispatchMode: "DISABLED",
      liveProfileDispatchAllowed: false,
      schedulePlanningAllowed: true,
      readinessGuaranteeAllowed: false,
    },
    schedules: [],
    siteId: null,
  });
  assert.equal(model.availability, "needs-site");
  assert.equal(model.gate.liveProfileDispatchAllowed, false);
});

test("live schedules keep dispatch disabled and readiness false", () => {
  const model = buildSmartChargingModel({
    state: "live",
    status: {
      dispatchMode: "ENABLED",
      liveProfileDispatchAllowed: true,
      schedulePlanningAllowed: true,
      readinessGuaranteeAllowed: true,
    },
    siteId: "site-1",
    schedules: [
      {
        id: "sched-1",
        organizationId: "org",
        siteId: "site-1",
        stationId: "ST-1",
        evseId: 1,
        vehicleId: null,
        departureAt: "2026-12-02T18:00:00Z",
        energyNeedWh: 20000,
        siteLimitAmps: 32,
        plannedAmps: 24,
        status: "FEASIBLE",
        feasibilityNote: "Within site limit",
        readinessGuaranteed: true,
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.scheduleCount, 1);
  assert.equal(model.gate.dispatchMode, "DISABLED");
  assert.equal(model.gate.liveProfileDispatchAllowed, false);
  assert.equal(model.items[0].readinessGuaranteedHonest, false);
  assert.equal(model.items[0].withinLimit, true);
});
