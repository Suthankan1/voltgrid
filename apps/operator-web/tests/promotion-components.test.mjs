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

const { buildPromotionModel } = loadModule("lib/promotion-model.ts");
const { PromotionView } = loadModule("components/payments/promotion-view.tsx");

test("PromotionView renders live rules with application disabled banner", () => {
  const model = buildPromotionModel({
    state: "live",
    status: {
      applicationMode: "DISABLED",
      liveApplicationAllowed: false,
      sandboxPublishAllowed: true,
      historicBillMutationAllowed: false,
    },
    rules: [
      {
        id: "rule-1",
        organizationId: "org_a",
        siteId: null,
        kind: "PERCENT_DISCOUNT",
        disclosureText: "10% off peak",
        percentOff: "10",
        effectiveFrom: "2026-12-01",
        effectiveTo: null,
        status: "PUBLISHED_SANDBOX",
        liveApplicationAuthorized: false,
        note: "sandbox",
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(PromotionView, { model }));
  assert.match(html, /Promotions/);
  assert.match(html, /Application gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /rule-1/);
  assert.match(html, /Live session application/);
});
