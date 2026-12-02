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
  const localRequire = (id) => {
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
  const fn = vm.runInThisContext(
    `(function(exports, require, module) {\n${outputText}\n})`,
  );
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { buildFleetPortalModel } = loadModule("lib/fleet-portal-model.ts");
const { FleetPortalView } = loadModule("components/fleets/fleet-portal-view.tsx");

test("FleetPortalView renders live registry with fail-closed finance banner", () => {
  const model = buildFleetPortalModel({
    state: "live",
    portalStatus: {
      financeViewMode: "DISABLED",
      financeViewsEnabled: false,
      readinessClaimAllowed: false,
    },
    fleets: [
      {
        id: "flt-1",
        organizationId: "org_a",
        name: "Colombo Depot",
        status: "ACTIVE",
        createdAt: "2026-12-01T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(FleetPortalView, { model }));
  assert.match(html, />Fleets</);
  assert.match(html, /FleetFinanceViewMode is DISABLED/);
  assert.match(html, /Colombo Depot/);
  assert.match(html, /flt-1/);
});

test("FleetPortalView distinguishes empty from unavailable", () => {
  const emptyHtml = renderToStaticMarkup(
    React.createElement(FleetPortalView, {
      model: buildFleetPortalModel({
        state: "live",
        portalStatus: {
          financeViewMode: "DISABLED",
          financeViewsEnabled: false,
          readinessClaimAllowed: false,
        },
        fleets: [],
      }),
    }),
  );
  assert.match(emptyHtml, /No fleets registered/);

  const unavailableHtml = renderToStaticMarkup(
    React.createElement(FleetPortalView, {
      model: buildFleetPortalModel({
        state: "unavailable",
        message: "Station API is not configured.",
      }),
    }),
  );
  assert.match(unavailableHtml, /Unable to load fleets/);
  assert.match(unavailableHtml, /Station API is not configured/);
});
