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

const chrome = loadModule("lib/route-planner-chrome.ts");
const policy = loadModule("lib/route-planner-policy.ts");

test("chrome empty state when gate live but no plan id", () => {
  const gate = {
    licensedRoutingProviderMode: "DISABLED",
    liveProviderAllowed: false,
    syntheticPlansAllowed: true,
    arrivalSocGuaranteed: false,
    chargerAvailabilityGuaranteed: false,
  };
  const model = chrome.buildRoutePlannerChromeModel({
    state: "live",
    gate,
    plan: null,
    interpretation: policy.interpretRoutePlan(null),
    gateInterpretation: policy.interpretRoutePlannerStatus(gate),
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.liveProviderAllowed, false);
  assert.equal(model.arrivalSocGuaranteed, false);
  assert.equal(model.plan, null);
});

test("chrome live plan refuses guarantee claims", () => {
  const gate = {
    licensedRoutingProviderMode: "DISABLED",
    liveProviderAllowed: false,
    syntheticPlansAllowed: true,
    arrivalSocGuaranteed: false,
    chargerAvailabilityGuaranteed: false,
  };
  const plan = {
    id: "plan-1",
    organizationId: "org",
    driverSubjectId: "drv",
    originLat: "6.9",
    originLon: "79.8",
    destLat: "7.0",
    destLon: "80.0",
    vehicleId: null,
    connectorType: "CCS2",
    locationConsent: true,
    status: "PLANNED_SYNTHETIC",
    uncertaintyNote: "Synthetic plan while licensed provider DISABLED",
    stops: [
      {
        id: "s1",
        sequenceNo: 1,
        stationId: "ST-1",
        stopLat: "6.95",
        stopLon: "79.9",
        freshnessStatus: "UNKNOWN",
        estimatedStopMinutes: 20,
      },
    ],
    arrivalSocGuaranteed: true,
    chargerAvailabilityGuaranteed: true,
    createdAt: "2026-12-02T07:00:00Z",
  };
  const model = chrome.buildRoutePlannerChromeModel({
    state: "live",
    gate,
    plan,
    interpretation: policy.interpretRoutePlan(plan),
    gateInterpretation: policy.interpretRoutePlannerStatus(gate),
  });
  assert.equal(model.availability, "live");
  assert.equal(model.plan?.arrivalSocClaim, false);
  assert.equal(model.plan?.chargerAvailabilityClaim, false);
  assert.equal(model.plan?.stops.length, 1);
});
