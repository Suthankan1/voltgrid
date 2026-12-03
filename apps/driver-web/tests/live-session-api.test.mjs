import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { afterEach, test } from "node:test";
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
      const target = path.resolve(path.dirname(absPath), cleaned);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const api = loadModule("lib/live-session-api.ts");

const originalFetch = globalThis.fetch;
const originalUrl = process.env.STATION_GRAPHQL_URL;
const keys = [
  "DRIVER_ORGANIZATION_ID",
  "DRIVER_SESSION_STATION_ID",
  "DRIVER_SESSION_TRANSACTION_ID",
  "STATION_GRAPHQL_AUTHORIZATION",
];
const originals = Object.fromEntries(keys.map(k => [k, process.env[k]]));

afterEach(() => {
  globalThis.fetch = originalFetch;
  if (originalUrl === undefined) delete process.env.STATION_GRAPHQL_URL;
  else process.env.STATION_GRAPHQL_URL = originalUrl;
  for (const key of keys) {
    if (originals[key] === undefined) delete process.env[key];
    else process.env[key] = originals[key];
  }
});

test("missing station/transaction target is unconfigured", async () => {
  delete process.env.DRIVER_SESSION_STATION_ID;
  delete process.env.DRIVER_SESSION_TRANSACTION_ID;
  const snapshot = await api.getDriverLiveSession({});
  assert.equal(snapshot.state, "unconfigured");
});

test("unconfigured station endpoint is unavailable", async () => {
  delete process.env.STATION_GRAPHQL_URL;
  const snapshot = await api.getDriverLiveSession({
    stationId: "STA-1",
    transactionId: "txn-1",
    organizationId: "org-1",
  });
  assert.equal(snapshot.state, "unavailable");
});

test("fetches poll-only driverLiveSession without payment success claims", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  globalThis.fetch = async (_url, options) => {
    assert.equal(options.cache, "no-store");
    const body = JSON.parse(options.body);
    assert.match(body.query, /driverLiveSession/);
    assert.deepEqual(body.variables, {
      stationId: "STA-1",
      transactionId: "txn-9",
      organizationId: "org-1",
    });
    return Response.json({
      data: {
        driverLiveSession: {
          stationId: "STA-1",
          transactionId: "txn-9",
          evseId: 1,
          lifecycleStatus: "ACTIVE",
          startedAt: "2026-12-02T07:00:00Z",
          endedAt: null,
          elapsedSeconds: 120,
          deliveredEnergyStatus: "KNOWN",
          deliveredEnergyKwh: 3.2,
          latestPowerKw: 7.1,
          socPercent: null,
          lastSampledAt: "2026-12-02T07:02:00Z",
          measurementFreshness: "FRESH",
          estimateStatus: "UNAVAILABLE",
          estimatedCostLkr: null,
          transportMode: "POLL_ONLY",
          paymentDisplayMode: "DISABLED",
          unknownFields: [],
          detail: "poll-only projection",
        },
      },
    });
  };

  const snapshot = await api.getDriverLiveSession({
    stationId: "STA-1",
    transactionId: "txn-9",
    organizationId: "org-1",
  });
  assert.equal(snapshot.state, "live");
  assert.equal(snapshot.session.transportMode, "POLL_ONLY");
  assert.equal(snapshot.session.paymentDisplayMode, "DISABLED");
  assert.equal(snapshot.interpretation.mayShowPaymentSuccess, false);
  assert.equal(snapshot.interpretation.mayShowSettledCost, false);
  assert.equal(snapshot.interpretation.mayPoll, true);
  assert.equal(snapshot.statusLabel, "session.status.observed");
});

test("a partial explicit selection never borrows identifiers from the configured session", () => {
  process.env.DRIVER_SESSION_STATION_ID = "default-station";
  process.env.DRIVER_SESSION_TRANSACTION_ID = "default-tx";
  assert.equal(api.resolveLiveSessionTarget({ stationId: "selected" }), null);
  assert.equal(api.resolveLiveSessionTarget({ transactionId: "selected" }), null);
  assert.equal(api.resolveLiveSessionTarget({}).transactionId, "default-tx");
});


test("malformed envelope and private backend errors are unavailable", async () => {
  process.env.STATION_GRAPHQL_URL = "https://station.example.test/graphql";
  const input = {
    organizationId: "org-1", stationId: "cp-1", transactionId: "tx-1",
    authHeaders: { Authorization: "Bearer fixture", "X-Tenant-Id": "org-1" },
  };

  for (const body of [{ data: {} }, { errors: [{ message: "internal fixture error" }] }]) {
    globalThis.fetch = async (_url, options) => {
      assert.equal(options.redirect, "error");
      return Response.json(body);
    };
    const result = await api.getDriverLiveSession(input);
    assert.equal(result.state, "unavailable");
    assert.equal(result.message, "Live session data could not be loaded.");
  }
  globalThis.fetch = async () => Response.json({ data: { driverLiveSession: null } });
  assert.equal((await api.getDriverLiveSession(input)).state, "missing");
});
