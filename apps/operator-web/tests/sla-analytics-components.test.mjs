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
    if (id.startsWith("./") || id.startsWith("@/")) {
      const target = id.startsWith("@/")
        ? path.resolve(srcDir, id.slice(2))
        : path.resolve(path.dirname(absPath), id);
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
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(
    mod.exports,
    localRequire,
    mod,
  );
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { buildSlaAnalyticsModel } = loadModule("lib/sla-analytics-model.ts");
const { SlaAnalyticsView } = loadModule("components/sla/sla-analytics-view.tsx");

test("SlaAnalyticsView renders live snapshots with fail-closed public claim banner", () => {
  const model = buildSlaAnalyticsModel({
    state: "live",
    status: {
      publicUptimeClaimMode: "DISABLED",
      publicUptimeClaimAllowed: false,
      zeroDenominatorCountsAsPerfect: false,
    },
    metrics: [
      {
        id: "m1",
        organizationId: "org",
        windowId: "w1",
        metricType: "AVAILABILITY",
        numerator: 9,
        denominator: 10,
        ratioBps: 9000,
        sampleSize: 10,
        insufficientData: false,
        provenance: "test",
        computedAt: "2026-12-02T06:00:00Z",
        publicUptimeClaimAllowed: false,
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(SlaAnalyticsView, { model }));
  assert.match(html, /SLA analytics/);
  assert.match(html, /PublicUptimeClaimMode is DISABLED/);
  assert.match(html, /AVAILABILITY|Availability/i);
});

test("SlaAnalyticsView distinguishes empty from unavailable", () => {
  const emptyHtml = renderToStaticMarkup(
    React.createElement(SlaAnalyticsView, {
      model: buildSlaAnalyticsModel({
        state: "live",
        status: {
          publicUptimeClaimMode: "DISABLED",
          publicUptimeClaimAllowed: false,
          zeroDenominatorCountsAsPerfect: false,
        },
        metrics: [],
      }),
    }),
  );
  assert.match(emptyHtml, /No SLA metric snapshots/);

  const unavailableHtml = renderToStaticMarkup(
    React.createElement(SlaAnalyticsView, {
      model: buildSlaAnalyticsModel({
        state: "unavailable",
        message: "Operations API is not configured.",
      }),
    }),
  );
  assert.match(unavailableHtml, /Unable to load SLA analytics/);
});
