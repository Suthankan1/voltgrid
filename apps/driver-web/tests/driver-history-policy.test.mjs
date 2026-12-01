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

const policy = loadModule("lib/driver-history-policy.ts");

test("history export and paid-invoice claims stay disabled", () => {
  assert.equal(policy.currentHistoryExportMode(), "DISABLED");
  assert.equal(policy.mayExportHistory(), false);
  assert.equal(policy.mayClaimPaidInvoice("UNSETTLED"), false);
  assert.equal(policy.mayClaimPaidInvoice("SETTLED"), false);
});

test("support reference prefers receipt number else station:tx", () => {
  assert.equal(
    policy.historySupportReference({
      missingReceipt: false,
      receiptNumber: "VG-R-1",
      stationId: "S1",
      transactionId: "T1",
    }),
    "VG-R-1"
  );
  assert.equal(
    policy.historySupportReference({
      missingReceipt: true,
      stationId: "S1",
      transactionId: "T1",
    }),
    "S1:T1"
  );
});

test("interpretDriverHistoryPage stays fail-closed for export and paid claims", () => {
  const honest = policy.interpretDriverHistoryPage({
    exportMode: "DISABLED",
    content: [{ receipt: { missingReceipt: true, paymentStatus: null, paidInvoiceClaim: false } }],
  });
  assert.equal(honest.mayExport, false);
  assert.equal(honest.mayClaimAnyPaidInvoice, false);

  const suspicious = policy.interpretDriverHistoryPage({
    exportMode: "ENABLED",
    content: [{ receipt: { missingReceipt: false, paymentStatus: "SETTLED", paidInvoiceClaim: true } }],
  });
  assert.equal(suspicious.mayExport, false);
  assert.equal(suspicious.mayClaimAnyPaidInvoice, false);
  assert.match(suspicious.detail, /suspicious/i);
});
