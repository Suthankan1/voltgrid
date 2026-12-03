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

const policy = loadTs("sla-analytics-policy.ts");
const { getSlaAnalyticsSnapshot, parseSlaAnalyticsStatus, parseSlaMetricSnapshot } = loadTs("sla-analytics-api.ts");
const { buildSlaAnalyticsModel } = loadTs("sla-analytics-model.ts");

const sampleMetric = {
  id: "m1",
  organizationId: "org",
  windowId: "w1",
  metricType: "AVAILABILITY",
  numerator: 9,
  denominator: 10,
  ratioBps: 9000,
  sampleSize: 10,
  insufficientData: false,
  provenance: "test",
  computedAt: "2026-12-02T06:00:00Z",
  publicUptimeClaimAllowed: false,
};

test("interpretSlaAnalyticsStatus stays fail-closed", () => {
  const suspicious = policy.interpretSlaAnalyticsStatus({
    publicUptimeClaimMode: "ENABLED",
    publicUptimeClaimAllowed: true,
    zeroDenominatorCountsAsPerfect: true,
  });
  assert.equal(suspicious.publicUptimeClaimAllowed, false);
  assert.equal(suspicious.zeroDenominatorCountsAsPerfect, false);
  assert.equal(suspicious.claimModeLabel, "DISABLED");
});

test("parsers reject malformed SLA payloads", () => {
  assert.equal(parseSlaAnalyticsStatus(null), null);
  assert.equal(parseSlaMetricSnapshot({ id: "m1" }), null);
  assert.equal(parseSlaMetricSnapshot({ ...sampleMetric, denominator: 0, insufficientData: true }), null);
  assert.ok(parseSlaMetricSnapshot(sampleMetric));
});

test("buildSlaAnalyticsModel distinguishes unavailable, empty, live", () => {
  assert.equal(
    buildSlaAnalyticsModel({ state: "unavailable", message: "down" }).availability,
    "unavailable",
  );
  assert.equal(
    buildSlaAnalyticsModel({
      state: "live",
      status: {
        publicUptimeClaimMode: "DISABLED",
        publicUptimeClaimAllowed: false,
        zeroDenominatorCountsAsPerfect: false,
      },
      metrics: [],
    }).availability,
    "empty",
  );
  const live = buildSlaAnalyticsModel({
    state: "live",
    status: {
      publicUptimeClaimMode: "DISABLED",
      publicUptimeClaimAllowed: false,
      zeroDenominatorCountsAsPerfect: false,
    },
    metrics: [
      sampleMetric,
      { ...sampleMetric, id: "m2", publicUptimeClaimAllowed: true, denominator: 0, insufficientData: true },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.metricCount, 2);
  assert.equal(live.items[0].mayPublishPublicClaim, false);
  assert.equal(live.items[1].publicClaimHonest, false);
});

const slaStatus = { publicUptimeClaimMode: "DISABLED", publicUptimeClaimAllowed: false, zeroDenominatorCountsAsPerfect: false };
const disabledCursor = { extensions: { code: "SLA_METRIC_CURSOR_UNCONFIGURED" } };

function mockSla(t, responses) {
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

test("SLA pages validate the active tenant, insufficient data, row limit and metadata", async t => {
  const info = { hasNextPage: true, endCursor: "sla.next" };
  const page = (nodes, pageInfo) => ({ data: {
    slaAnalyticsStatus: slaStatus, slaMetricConnection: { nodes, pageInfo },
  } });
  const requests = mockSla(t, [
    page([{ ...sampleMetric, denominator: 0, numerator: 0, ratioBps: null, sampleSize: 0, insufficientData: true }], info),
    page([{ ...sampleMetric, organizationId: "org_other" }], info),
    page(Array(21).fill(sampleMetric), info),
    page([sampleMetric], { ...info, endCursor: "current" }),
    page([], info),
    page([], { hasNextPage: false, endCursor: null }),
  ]);
  assert.equal((await getSlaAnalyticsSnapshot(null)).state, "unavailable");
  for (const cursor of ["", ["one", "two"], "x".repeat(513)]) {
    assert.match((await getSlaAnalyticsSnapshot("org", cursor)).message, /no longer valid/);
  }
  assert.equal(requests.length, 0);
  const initial = await getSlaAnalyticsSnapshot("org");
  assert.equal(initial.nextCursor, "sla.next");
  assert.equal(initial.metrics[0].ratioBps, null);
  for (let i = 0; i < 4; i++) {
    assert.equal((await getSlaAnalyticsSnapshot("org", "current")).state, "unavailable");
  }
  const empty = await getSlaAnalyticsSnapshot("org", "current");
  assert.deepEqual(empty.metrics, []);
  assert.equal(empty.nextCursor, null);
  assert.deepEqual(requests[0].variables, { organizationId: "org", after: null });
  assert.deepEqual(requests[5].variables, { organizationId: "org", after: "current" });
});

test("only an initial SLA request with unavailable pagination may load the bounded legacy list", async t => {
  const legacy = nodes => ({ data: { slaAnalyticsStatus: slaStatus, slaMetrics: nodes } });
  const unknownField = { extensions: { classification: "ValidationError" },
    message: "Validation error (FieldUndefined@[slaMetricConnection])" };
  const denied = { extensions: { code: "OPERATIONS_PERMISSION_DENIED" } };
  const requests = mockSla(t, [
    { errors: [disabledCursor] }, legacy([sampleMetric]),
    { errors: [unknownField] }, legacy([sampleMetric]),
    { errors: [disabledCursor] },
    { errors: [disabledCursor, denied] },
    { errors: [{ extensions: { code: "BAD_REQUEST" }, message: "Invalid sla metric cursor" }] },
    { errors: [disabledCursor] }, legacy(Array(51).fill(sampleMetric)),
  ]);
  for (let i = 0; i < 2; i++) {
    const bounded = await getSlaAnalyticsSnapshot("org");
    assert.equal(bounded.limited, true);
    assert.equal(bounded.nextCursor, null);
  }
  assert.match((await getSlaAnalyticsSnapshot("org", "current")).message, /pagination is unavailable/);
  assert.equal((await getSlaAnalyticsSnapshot("org")).state, "unavailable");
  assert.match((await getSlaAnalyticsSnapshot("org", "expired")).message, /no longer valid/);
  assert.equal((await getSlaAnalyticsSnapshot("org")).state, "unavailable");
  assert.deepEqual(requests.map(request => request.query.includes("OperatorSlaAnalyticsLegacy")),
    [false, true, false, true, false, false, false, false, true]);
});
