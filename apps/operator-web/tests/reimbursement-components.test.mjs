import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");

const srcDir = path.resolve(new URL("../src", import.meta.url).pathname);
const cache = new Map();

function loadModule(relPath) {
  const absPath = path.resolve(srcDir, relPath);
  if (cache.has(absPath)) return cache.get(absPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      jsx: ts.JsxEmit.ReactJSX,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = id => {
    if (id.startsWith("./")) {
      const target = path.resolve(path.dirname(absPath), id);
      const file = statSync(`${target}.tsx`, { throwIfNoEntry: false })
        ? `${target}.tsx`
        : `${target}.ts`;
      return loadModule(path.relative(srcDir, file));
    }
    if (id.startsWith("@/")) {
      const target = path.resolve(srcDir, id.slice(2));
      const file = statSync(`${target}.tsx`, { throwIfNoEntry: false })
        ? `${target}.tsx`
        : `${target}.ts`;
      return loadModule(path.relative(srcDir, file));
    }
    if (id === "next/link") {
      return function Link({ href, children, ...props }) {
        return React.createElement("a", { href, ...props }, children);
      };
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { buildReimbursementModel } = loadModule("lib/reimbursement-model.ts");
const { ReimbursementView } = loadModule("components/fleets/reimbursement-view.tsx");

test("ReimbursementView renders live claims with payout disabled banner", () => {
  const model = buildReimbursementModel({
    state: "live",
    status: {
      payoutMode: "DISABLED",
      payoutEnabled: false,
      accountingExportAllowed: true,
    },
    fleetId: "flt-1",
    claims: [
      {
        id: "claim-1",
        organizationId: "org_a",
        fleetId: "flt-1",
        policyId: "pol-1",
        driverSubjectId: "drv-1",
        vehicleId: null,
        chargingType: "HOME",
        evidenceRef: "ev-1",
        sessionRef: null,
        energyWh: 12000,
        claimedMinor: 4500,
        approvedMinor: 4500,
        currency: "LKR",
        status: "APPROVED",
        reviewNote: null,
        payoutApplied: false,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T01:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(ReimbursementView, { model }));
  assert.match(html, /Fleet reimbursements/);
  assert.match(html, /Payout gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /claim-1/);
  assert.match(html, /Bank \/ payroll payout/);
  assert.match(html, /export eligible/);
});
