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
  const localRequire = (id) => {
    if (id === "@/lib/auth" || id.endsWith("/auth") || id === "./auth") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))),
      );
    }
    return require(id);
  };
  vm.runInThisContext(
    `(function(exports, require, module) {\n${outputText}\n})`,
  )(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/solar-bess-policy.ts");
const { parseSolarBessPlan, parseSolarBessStatus } = loadModule(
  "lib/solar-bess-api.ts",
);
const { buildSolarBessModel } = loadModule("lib/solar-bess-model.ts");

test("solar/BESS live dispatch stays disabled", () => {
  assert.equal(policy.SOLAR_BESS_DISPATCH_MODE, "DISABLED");
  assert.equal(policy.mayDispatchLiveSolarBessSetpoint(), false);
  assert.equal(policy.mayAuthorizePartnerIntegration(), false);
});

test("interpretSolarBessStatus stays fail-closed", () => {
  const suspicious = policy.interpretSolarBessStatus({
    dispatchMode: "ENABLED",
    liveInverterDispatchAllowed: true,
    shadowPlanningAllowed: true,
    safeFallbackPreferredOnStaleTelemetry: true,
  });
  assert.equal(suspicious.liveInverterDispatchAllowed, false);
  assert.equal(suspicious.dispatchMode, "DISABLED");
  assert.equal(suspicious.shadowPlanningAllowed, true);
});

test("parsers and model withhold live dispatch claims", () => {
  assert.equal(parseSolarBessStatus(null), null);
  assert.ok(
    parseSolarBessPlan({
      id: "plan_1",
      organizationId: "org_a",
      siteId: "site-1",
      snapshotId: "snap_1",
      status: "OPTIMIZED_SHADOW",
      targetBatteryPowerWatts: -2000,
      expectedGridImportWatts: 5000,
      respectsBatteryBounds: true,
      respectsInverterLimits: true,
      respectsGridImportCap: true,
      liveDispatchAuthorized: true,
      rationale: "shadow only",
      version: 1,
      createdAt: "2026-12-02T06:00:00Z",
      updatedAt: "2026-12-02T06:00:00Z",
    }),
  );
  const live = buildSolarBessModel({
    state: "live",
    status: {
      dispatchMode: "DISABLED",
      liveInverterDispatchAllowed: false,
      shadowPlanningAllowed: true,
      safeFallbackPreferredOnStaleTelemetry: true,
    },
    siteId: "site-1",
    plans: [
      {
        id: "plan_1",
        organizationId: "org_a",
        siteId: "site-1",
        snapshotId: "snap_1",
        status: "OPTIMIZED_SHADOW",
        targetBatteryPowerWatts: -2000,
        expectedGridImportWatts: 5000,
        respectsBatteryBounds: true,
        respectsInverterLimits: true,
        respectsGridImportCap: true,
        liveDispatchAuthorized: true,
        rationale: "shadow only",
        version: 1,
        createdAt: "2026-12-02T06:00:00Z",
        updatedAt: "2026-12-02T06:00:00Z",
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.gate.liveInverterDispatchAllowed, false);
  assert.equal(live.plans[0].liveDispatchAuthorizedHonest, false);
});
