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

const download = loadModule("lib/session-receipt-download.ts");

const unsettled = {
  id: "r1",
  organizationId: "org-1",
  receiptNumber: "VG-R-100",
  receiptSequence: 100,
  stationId: "STA-1",
  transactionId: "txn-1",
  tariffVersionId: "tv-1",
  currency: "LKR",
  timezone: "Asia/Colombo",
  lifecycleStatus: "ISSUED",
  paymentStatus: "UNSETTLED",
  billOutcome: "ESTIMATE",
  subtotalLkr: 100,
  taxTotalLkr: 0,
  totalLkr: 100,
  meterQuality: "VALID",
  createdAt: "2026-12-02T06:00:00Z",
  createdBy: "system",
  paidInvoiceClaim: false,
  paymentCaptureEnabled: false,
};

test("UNSETTLED receipt downloads as estimate record, never paid invoice", () => {
  const artifact = download.formatSessionReceiptDownloadJson(unsettled);
  assert.equal(artifact.paidInvoiceClaim, false);
  assert.equal(artifact.paymentCaptureEnabled, false);
  assert.equal(artifact.label, "unsettled-estimate-record");
  assert.match(artifact.body, /not a paid invoice/i);
  assert.match(artifact.fileName, /VG-R-100\.json/);

  const text = download.formatSessionReceiptDownloadText(unsettled);
  assert.equal(text.mimeType, "text/plain");
  assert.match(text.body, /UNSETTLED\/PENDING/);
  assert.match(text.body, /not a paid invoice/i);
});

test("refuses paidInvoiceClaim payloads while capture stays disabled", () => {
  assert.throws(
    () =>
      download.formatSessionReceiptDownloadJson({
        ...unsettled,
        paymentStatus: "SETTLED",
        paymentIntentId: "pi_1",
        paidInvoiceClaim: true,
      }),
    /paid-invoice claim/i,
  );
});

test("refuses paymentCaptureEnabled true", () => {
  assert.throws(
    () =>
      download.formatSessionReceiptDownloadJson({
        ...unsettled,
        paymentCaptureEnabled: true,
      }),
    /paymentCaptureEnabled is true/,
  );
});
