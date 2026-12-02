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

const { buildCorporateAllowanceModel } = loadModule("lib/corporate-allowance-model.ts");
const { CorporateAllowanceView } = loadModule(
  "components/fleets/corporate-allowance-view.tsx",
);

test("CorporateAllowanceView renders live rules with settlement disabled banner", () => {
  const model = buildCorporateAllowanceModel({
    state: "live",
    status: { settlementMode: "DISABLED", settlementEnabled: false },
    fleetId: "flt-1",
    rules: [
      {
        id: "rule-1",
        organizationId: "org_a",
        fleetId: "flt-1",
        version: 2,
        currency: "LKR",
        periodTimezone: "Asia/Colombo",
        periodStart: "2026-12-01",
        periodEnd: "2026-12-31",
        budgetMinor: 50000,
        scopeType: "FLEET",
        scopeId: null,
        status: "ACTIVE",
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(
    React.createElement(CorporateAllowanceView, { model }),
  );
  assert.match(html, /Corporate allowances/);
  assert.match(html, /Settlement gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /rule-1/);
  assert.match(html, /Provider settlement/);
});
