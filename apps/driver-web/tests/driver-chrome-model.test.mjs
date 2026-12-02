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
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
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

const chrome = loadTs("driver-chrome-model.ts");
const { DISABLED_DRIVER_SHELL_STATUS } = loadTs("driver-shell-status-policy.ts");

test("primary chrome nav covers discover through support", () => {
  const nav = chrome.driverPrimaryChromeNav();
  const ids = nav.map((item) => item.id);
  assert.deepEqual(ids, ["discover", "qr", "session", "history", "support"]);
  assert.equal(nav[0].href, "/discover");
});

test("discover and session chrome keep live gates off", () => {
  const shell = {
    state: "live",
    status: { ...DISABLED_DRIVER_SHELL_STATUS },
    detail: "all live capabilities DISABLED",
  };
  const discover = chrome.buildDiscoverChromeModel(shell);
  assert.equal(discover.mapTilesAllowed, false);
  assert.equal(discover.liveRemoteAllowed, false);

  const session = chrome.buildSessionChromeModel(shell);
  assert.equal(session.liveActionsAllowed, false);
});

test("history chrome withholds export and invents no paid invoice claims", () => {
  const unavailable = chrome.buildHistoryChromeModel({
    state: "unavailable",
    message: "Station API is not configured.",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "history page missing" },
  });
  assert.equal(unavailable.availability, "unavailable");
  assert.equal(unavailable.exportAllowed, false);

  const live = chrome.buildHistoryChromeModel({
    state: "live",
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    hasNext: false,
    exportMode: "DISABLED",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "export DISABLED" },
    items: [
      {
        organizationId: "org",
        stationId: "CP-1",
        transactionId: "TX-1",
        evseId: 1,
        lifecycleStatus: "ENDED",
        completenessStatus: "COMPLETE",
        startedAt: "2026-12-02T06:00:00Z",
        endedAt: "2026-12-02T07:00:00Z",
        linkedAt: "2026-12-02T07:01:00Z",
        receipt: {
          missingReceipt: false,
          receiptId: "rcpt-1",
          receiptNumber: "R-1",
          lifecycleStatus: "FINAL",
          paymentStatus: "SETTLED",
          totalLkr: 1200,
          paidInvoiceClaim: true,
        },
        supportReference: "R-1",
        exportAllowed: true,
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.exportAllowed, false);
  assert.match(live.items[0].paymentLabel, /withheld|DISABLED/i);
  assert.equal(live.items[0].canDownloadReceipt, false);
  assert.match(live.items[0].downloadWithholdReason, /Paid-invoice claim/i);
});

test("history chrome allows estimate receipt download when claim stays false", () => {
  const live = chrome.buildHistoryChromeModel({
    state: "live",
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    hasNext: false,
    exportMode: "DISABLED",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "export DISABLED" },
    items: [
      {
        organizationId: "org",
        stationId: "CP-2",
        transactionId: "TX-2",
        evseId: 1,
        lifecycleStatus: "ENDED",
        completenessStatus: "COMPLETE",
        startedAt: "2026-12-02T06:00:00Z",
        endedAt: "2026-12-02T07:00:00Z",
        linkedAt: "2026-12-02T07:01:00Z",
        receipt: {
          missingReceipt: false,
          receiptId: "rcpt-2",
          receiptNumber: "VG-R-2",
          lifecycleStatus: "ISSUED",
          paymentStatus: "UNSETTLED",
          totalLkr: 250,
          paidInvoiceClaim: false,
        },
        supportReference: "VG-R-2",
        exportAllowed: false,
      },
    ],
  });
  assert.equal(live.items[0].canDownloadReceipt, true);
  assert.equal(live.items[0].receiptId, "rcpt-2");
  assert.equal(live.items[0].downloadWithholdReason, null);
});

test("payment chrome stays capture-disabled", () => {
  const payment = chrome.buildPaymentChromeModel();
  assert.equal(payment.captureEnabled, false);
});
