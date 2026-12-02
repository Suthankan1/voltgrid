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

const { buildHostPortalModel } = loadModule("lib/host-portal-model.ts");
const { HostPortalView } = loadModule("components/host/host-portal-view.tsx");

test("HostPortalView renders live sites with finance disabled banner", () => {
  const model = buildHostPortalModel({
    state: "live",
    status: {
      pilotMode: "READ_ONLY_OPERATIONS",
      financeViewMode: "DISABLED",
      uptimeClaimAllowed: false,
      financeViewsEnabled: false,
    },
    sites: [
      {
        organizationId: "org_a",
        siteId: "site-1",
        siteName: "Depot A",
        stationCount: 3,
        onlineStationCount: 1,
        freshness: "FRESH",
        observedAt: "2026-12-02T00:00:00Z",
        note: "assignment-scoped",
        uptimeClaimAllowed: false,
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(HostPortalView, { model }));
  assert.match(html, /Host-owned sites/);
  assert.match(html, /Finance and uptime gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /Depot A/);
  assert.match(html, /Finance views/);
  assert.match(html, /uptimeClaim=false/);
});
