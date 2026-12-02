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

const policy = loadTs("predictive-maintenance-policy.ts");
const { parseMaintenanceAnomalyAlert, parsePredictiveMaintenanceStatus } = loadTs(
  "predictive-maintenance-api.ts",
);
const { buildPredictiveMaintenanceModel } = loadTs("predictive-maintenance-model.ts");

const sampleAlert = {
  id: "maa-1",
  organizationId: "org_a",
  stationId: "ST-1",
  evseId: 1,
  ruleCode: "STALE_TELEMETRY",
  severity: "MEDIUM",
  evidence: "No heartbeat for 45m",
  sampleSize: 12,
  mode: "SHADOW",
  reviewStatus: "PENDING",
  createdAt: "2026-12-02T06:00:00Z",
  reviewedAt: null,
  automatedShutdownAllowed: false,
};

test("automated shutdown and operator-facing predictions stay disabled", () => {
  assert.equal(policy.AUTOMATED_SHUTDOWN_MODE, "DISABLED");
  assert.equal(policy.ANOMALY_ALERT_MODE, "SHADOW");
  assert.equal(policy.mayAutomateEquipmentShutdown(), false);
  assert.equal(policy.isOperatorFacingPredictionEnabled(), false);
});

test("interpretPredictiveMaintenanceStatus stays fail-closed", () => {
  const suspicious = policy.interpretPredictiveMaintenanceStatus({
    automatedShutdownMode: "ENABLED",
    automatedShutdownAllowed: true,
    alertMode: "LIVE",
  });
  assert.equal(suspicious.automatedShutdownAllowed, false);
  assert.equal(suspicious.shutdownModeLabel, "DISABLED");
  assert.equal(suspicious.alertModeLabel, "SHADOW");
});

test("parsers reject malformed anomaly payloads", () => {
  assert.equal(parsePredictiveMaintenanceStatus(null), null);
  assert.equal(parseMaintenanceAnomalyAlert({ ...sampleAlert, severity: "CRITICAL" }), null);
  assert.ok(parseMaintenanceAnomalyAlert(sampleAlert));
});

test("buildPredictiveMaintenanceModel distinguishes unavailable, empty, live", () => {
  assert.equal(
    buildPredictiveMaintenanceModel({ state: "unavailable", message: "down" }).availability,
    "unavailable",
  );
  assert.equal(
    buildPredictiveMaintenanceModel({
      state: "live",
      status: {
        automatedShutdownMode: "DISABLED",
        automatedShutdownAllowed: false,
        alertMode: "SHADOW",
      },
      alerts: [],
    }).availability,
    "empty",
  );
  const live = buildPredictiveMaintenanceModel({
    state: "live",
    status: {
      automatedShutdownMode: "DISABLED",
      automatedShutdownAllowed: false,
      alertMode: "SHADOW",
    },
    alerts: [
      sampleAlert,
      {
        ...sampleAlert,
        id: "maa-2",
        reviewStatus: "CONFIRMED",
        automatedShutdownAllowed: true,
        mode: "LIVE",
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.pendingCount, 1);
  assert.equal(live.items[1].shutdownClaimHonest, false);
  assert.equal(live.items[1].alertModeHonest, false);
  assert.equal(live.items[1].automatedShutdownAllowed, false);
});
