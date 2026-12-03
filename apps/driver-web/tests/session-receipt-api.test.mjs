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

const api = loadModule("lib/session-receipt-api.ts");

const originalFetch = globalThis.fetch;
const originalUrl = process.env.STATION_GRAPHQL_URL;
const originalAuth = process.env.STATION_GRAPHQL_AUTHORIZATION;

afterEach(() => {
  globalThis.fetch = originalFetch;
  if (originalUrl === undefined) delete process.env.STATION_GRAPHQL_URL;
  else process.env.STATION_GRAPHQL_URL = originalUrl;
  if (originalAuth === undefined) delete process.env.STATION_GRAPHQL_AUTHORIZATION;
  else process.env.STATION_GRAPHQL_AUTHORIZATION = originalAuth;
});

test("missing org/receipt id is missing", async () => {
  assert.equal((await api.getSessionReceipt("", "r1")).state, "missing");
  assert.equal((await api.getSessionReceipt("org", "")).state, "missing");
});

test("unconfigured station endpoint is unavailable", async () => {
  delete process.env.STATION_GRAPHQL_URL;
  assert.equal((await api.getSessionReceipt("org", "r1")).state, "unavailable");
});

test("fetches sessionReceipt and builds download artifact", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  globalThis.fetch = async (_url, options) => {
    assert.equal(options.cache, "no-store");
    const body = JSON.parse(options.body);
    assert.match(body.query, /sessionReceipt:\s*driverSessionReceipt\(/);
    assert.deepEqual(body.variables, { organizationId: "org-1", receiptId: "r1" });
    return Response.json({
      data: {
        sessionReceipt: {
          id: "r1",
          organizationId: "org-1",
          receiptNumber: "VG-R-9",
          receiptSequence: 9,
          stationId: "STA-1",
          transactionId: "txn-9",
          siteId: null,
          evseId: 1,
          quoteId: "q1",
          tariffVersionId: "tv1",
          currency: "LKR",
          timezone: "Asia/Colombo",
          lifecycleStatus: "ISSUED",
          paymentStatus: "UNSETTLED",
          paymentIntentId: null,
          billOutcome: "ESTIMATE",
          reviewReason: null,
          subtotalLkr: 250.5,
          taxTotalLkr: 0,
          totalLkr: 250.5,
          energyKwh: 10,
          durationMinutes: 30,
          idleMinutes: 0,
          meterQuality: "VALID",
          issuedAt: "2026-12-02T07:00:00Z",
          createdAt: "2026-12-02T07:00:00Z",
          createdBy: "tester",
          paidInvoiceClaim: false,
          paymentCaptureEnabled: false,
        },
      },
    });
  };

  const snapshot = await api.getSessionReceipt("org-1", "r1");
  assert.equal(snapshot.state, "found");
  assert.equal(snapshot.receipt.receiptNumber, "VG-R-9");

  const download = await api.downloadSessionReceiptJson("org-1", "r1");
  assert.equal(download.state, "ready");
  assert.equal(download.artifact.paidInvoiceClaim, false);
  assert.equal(download.artifact.label, "unsettled-estimate-record");
  assert.match(download.artifact.body, /not a paid invoice/i);

  for (const mismatch of [{ id: "other" }, { organizationId: "other" }]) {
    globalThis.fetch = async () => Response.json({
      data: { sessionReceipt: { ...snapshot.receipt, ...mismatch } },
    });
    assert.equal((await api.downloadSessionReceiptText("org-1", "r1")).state, "unavailable");
    assert.equal((await api.downloadSessionReceiptJson("org-1", "r1")).state, "unavailable");
  }
});

test("driver errors withhold upstream diagnostics", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  for (const failure of [
    async () => Response.json({ errors: [{ message: "internal-diagnostic-marker" }] }),
    async () => { throw new Error("internal-diagnostic-marker"); },
  ]) {
    globalThis.fetch = failure;
    const result = await api.getSessionReceipt("org", "receipt");
    assert.equal(result.state, "unavailable");
    assert.doesNotMatch(result.detail, /internal-diagnostic-marker/);
  }
});
