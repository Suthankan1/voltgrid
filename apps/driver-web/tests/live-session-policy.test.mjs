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
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/live-session-policy.ts");
const offline = loadModule("lib/offline-shell-policy.ts");

test("live session stays poll-only without payment success", () => {
  assert.equal(policy.currentTransportMode(), "POLL_ONLY");
  assert.equal(policy.mayShowPaymentSuccess(), false);
  assert.deepEqual([...policy.LIVE_SESSION_POLL_BACKOFF_MS], [1000, 2000, 5000, 10000]);
});

test("stale and unknown measurements are not definitive; offline never claims availability", () => {
  assert.equal(policy.mayClaimDefinitiveMeasurement("FRESH"), true);
  assert.equal(policy.mayClaimDefinitiveMeasurement("STALE"), false);
  assert.equal(policy.mayClaimDefinitiveMeasurement("UNKNOWN"), false);
  assert.equal(policy.offlineSessionStatusLabel("STALE"), "session.status.stale");
  assert.equal(offline.offlineAvailabilityClaimAllowed(), false);
  assert.equal(offline.mayCacheOffline("session-status"), true);
  assert.equal(offline.mayCacheOffline("financial"), false);
});

test("interpretLiveSessionSnapshot stays fail-closed for payment and suspicious modes", () => {
  const honest = policy.interpretLiveSessionSnapshot({
    transportMode: "POLL_ONLY",
    paymentDisplayMode: "DISABLED",
    measurementFreshness: "FRESH",
    deliveredEnergyStatus: "KNOWN",
    estimateStatus: "UNAVAILABLE",
  });
  assert.equal(honest.mayPoll, true);
  assert.equal(honest.mayShowPaymentSuccess, false);
  assert.equal(honest.mayClaimDefinitiveMeasurement, true);
  assert.equal(honest.mayShowSettledCost, false);

  const suspicious = policy.interpretLiveSessionSnapshot({
    transportMode: "STREAMING_ENABLED",
    paymentDisplayMode: "ENABLED",
    measurementFreshness: "FRESH",
    deliveredEnergyStatus: "KNOWN",
    estimateStatus: "SETTLED",
  });
  assert.equal(suspicious.mayPoll, false);
  assert.equal(suspicious.mayShowPaymentSuccess, false);
  assert.equal(suspicious.mayShowSettledCost, false);
  assert.match(suspicious.detail, /suspicious/i);
});

test("Accepted≠charging and Observed≠payment/charging claims while gates DISABLED", () => {
  assert.equal(policy.acceptedCommandImpliesCharging(), false);
  assert.equal(policy.observedMeasurementImpliesChargingOrPayment("FRESH"), false);
  assert.equal(policy.offlineSessionStatusLabel("FRESH"), "session.status.observed");

  const observed = policy.interpretLiveSessionSnapshot({
    transportMode: "POLL_ONLY",
    paymentDisplayMode: "DISABLED",
    measurementFreshness: "FRESH",
    deliveredEnergyStatus: "KNOWN",
    estimateStatus: "AVAILABLE",
  });
  assert.equal(observed.mayShowPaymentSuccess, false);
  assert.equal(observed.mayShowSettledCost, false);
  assert.equal(observed.mayClaimDefinitiveMeasurement, true);
});

test("unknown transport or payment modes cannot publish definitive readings", () => {
  for (const [transportMode, paymentDisplayMode] of [["PUSH", "DISABLED"], ["POLL_ONLY", "PENDING"], ["POLL_ONLY", ""]]) {
    const view = policy.interpretLiveSessionSnapshot({ transportMode, paymentDisplayMode,
      deliveredEnergyStatus: "KNOWN", measurementFreshness: "FRESH", estimateStatus: "UNAVAILABLE" });
    assert.equal(view.mayClaimDefinitiveMeasurement, false);
    assert.equal(view.mayPoll, false);
  }
});
