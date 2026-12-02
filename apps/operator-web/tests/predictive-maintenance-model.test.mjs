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
      return { getAuthHeaders: async () => ({ Authorization: "Bearer fixture" }) };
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
const { getPredictiveMaintenanceSnapshot, parseMaintenanceAnomalyAlert, parsePredictiveMaintenanceStatus } = loadTs(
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

const shadowStatus = { automatedShutdownMode: "DISABLED", automatedShutdownAllowed: false, alertMode: "SHADOW" };
const disabledCursor = { extensions: { code: "MAINTENANCE_ALERT_CURSOR_UNCONFIGURED" } };

function mockMaintenance(t, responses) {
  const original = process.env.OPERATIONS_GRAPHQL_URL;
  process.env.OPERATIONS_GRAPHQL_URL = "http://127.0.0.1:4311/graphql";
  const requests = [];
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    assert.equal(options.cache, "no-store");
    assert.equal(options.headers.Authorization, "Bearer fixture");
    assert.ok(responses.length, "unexpected request");
    requests.push(JSON.parse(options.body));
    return Response.json(responses.shift());
  });
  t.after(() => {
    if (original === undefined) delete process.env.OPERATIONS_GRAPHQL_URL;
    else process.env.OPERATIONS_GRAPHQL_URL = original;
    assert.equal(responses.length, 0);
  });
  return requests;
}

test("maintenance pages validate the active tenant, review state, row limit and metadata", async t => {
  const info = { hasNextPage: true, endCursor: "alert.next" };
  const page = (nodes, pageInfo) => ({ data: {
    predictiveMaintenanceStatus: shadowStatus, maintenanceAnomalyAlertConnection: { nodes, pageInfo },
  } });
  const requests = mockMaintenance(t, [
    page([{ ...sampleAlert, reviewStatus: "DISMISSED" }], info),
    page([{ ...sampleAlert, organizationId: "org_other" }], info),
    page(Array(21).fill(sampleAlert), info),
    page([sampleAlert], { ...info, endCursor: "current" }),
    page([], info),
    page([], { hasNextPage: false, endCursor: null }),
  ]);
  assert.equal((await getPredictiveMaintenanceSnapshot(null)).state, "unavailable");
  for (const cursor of ["", ["one", "two"], "x".repeat(513)]) {
    assert.match((await getPredictiveMaintenanceSnapshot("org_a", cursor)).message, /no longer valid/);
  }
  assert.equal(requests.length, 0);
  const initial = await getPredictiveMaintenanceSnapshot("org_a");
  assert.equal(initial.nextCursor, "alert.next");
  assert.equal(initial.alerts[0].reviewStatus, "DISMISSED");
  for (let i = 0; i < 4; i++) {
    assert.equal((await getPredictiveMaintenanceSnapshot("org_a", "current")).state, "unavailable");
  }
  const empty = await getPredictiveMaintenanceSnapshot("org_a", "current");
  assert.deepEqual(empty.alerts, []);
  assert.equal(empty.nextCursor, null);
  assert.deepEqual(requests[0].variables, { organizationId: "org_a", after: null });
  assert.deepEqual(requests[5].variables, { organizationId: "org_a", after: "current" });
});

test("only an initial maintenance request with unavailable pagination may load the bounded legacy list", async t => {
  const legacy = nodes => ({ data: { predictiveMaintenanceStatus: shadowStatus, maintenanceAnomalyAlerts: nodes } });
  const unknownField = { extensions: { classification: "ValidationError" },
    message: "Validation error (FieldUndefined@[maintenanceAnomalyAlertConnection])" };
  const denied = { extensions: { code: "OPERATIONS_PERMISSION_DENIED" } };
  const requests = mockMaintenance(t, [
    { errors: [disabledCursor] }, legacy([sampleAlert]),
    { errors: [unknownField] }, legacy([sampleAlert]),
    { errors: [disabledCursor] },
    { errors: [disabledCursor, denied] },
    { errors: [{ extensions: { code: "BAD_REQUEST" }, message: "Invalid maintenance alert cursor" }] },
    { errors: [disabledCursor] }, legacy(Array(51).fill(sampleAlert)),
  ]);
  for (let i = 0; i < 2; i++) {
    const bounded = await getPredictiveMaintenanceSnapshot("org_a");
    assert.equal(bounded.limited, true);
    assert.equal(bounded.nextCursor, null);
  }
  assert.match((await getPredictiveMaintenanceSnapshot("org_a", "current")).message, /pagination is unavailable/);
  assert.equal((await getPredictiveMaintenanceSnapshot("org_a")).state, "unavailable");
  assert.match((await getPredictiveMaintenanceSnapshot("org_a", "expired")).message, /no longer valid/);
  assert.equal((await getPredictiveMaintenanceSnapshot("org_a")).state, "unavailable");
  assert.deepEqual(requests.map(request => request.query.includes("OperatorPredictiveMaintenanceLegacy")),
    [false, true, false, true, false, false, false, false, true]);
});
