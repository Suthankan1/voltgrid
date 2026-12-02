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
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))),
      );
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

const policy = loadModule("lib/session-receipt-policy.ts");
const { buildSessionReceiptModel } = loadModule("lib/session-receipt-model.ts");

test("receipt gates refuse capture and unsettled paid-invoice echoes", () => {
  const interpreted = policy.interpretSessionReceiptGate({
    paymentStatus: "UNSETTLED",
    paidInvoiceClaim: true,
    paymentCaptureEnabled: true,
    currency: "LKR",
  });
  assert.equal(interpreted.paymentCaptureEnabled, false);
  assert.equal(interpreted.paidInvoiceClaim, false);
  assert.equal(interpreted.unsettledEstimate, true);
  assert.equal(policy.mayCaptureLicensedPayment(), false);
});

test("receipt model requires receiptId and matches session transaction", () => {
  const needs = buildSessionReceiptModel({
    snapshot: null,
    expectedTransactionId: "TX-1",
    receiptIdParam: null,
  });
  assert.equal(needs.availability, "needs-receipt-id");

  const found = buildSessionReceiptModel({
    snapshot: {
      state: "found",
      receipt: {
        id: "rcpt_1",
        organizationId: "org_a",
        receiptNumber: "VG-1",
        receiptSequence: 1,
        stationId: "CP-1",
        transactionId: "TX-1",
        tariffVersionId: "tv_1",
        currency: "LKR",
        timezone: "Asia/Colombo",
        lifecycleStatus: "ISSUED",
        paymentStatus: "UNSETTLED",
        billOutcome: "OK",
        subtotalLkr: 100,
        taxTotalLkr: 0,
        totalLkr: 100,
        createdAt: "2026-12-01T00:00:00Z",
        createdBy: "system",
        energyKwh: 10,
        durationMinutes: 30,
        paidInvoiceClaim: true,
        paymentCaptureEnabled: true,
      },
    },
    expectedTransactionId: "TX-1",
    receiptIdParam: "rcpt_1",
  });
  assert.equal(found.availability, "found");
  assert.equal(found.matchesSession, true);
  assert.equal(found.gate.paidInvoiceClaim, false);
  assert.equal(found.gate.paymentCaptureEnabled, false);
});
