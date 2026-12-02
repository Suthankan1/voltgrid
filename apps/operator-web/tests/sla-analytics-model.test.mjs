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

const policy = loadTs("sla-analytics-policy.ts");
const { parseSlaAnalyticsStatus, parseSlaMetricSnapshot } = loadTs("sla-analytics-api.ts");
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
