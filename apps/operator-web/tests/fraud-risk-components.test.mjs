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

const { buildFraudRiskModel } = loadModule("lib/fraud-risk-model.ts");
const { FraudRiskQueueView } = loadModule("components/risk/fraud-risk-queue-view.tsx");

test("FraudRiskQueueView renders live queue with fail-closed adverse banner", () => {
  const model = buildFraudRiskModel({
    state: "live",
    status: {
      adverseActionMode: "DISABLED",
      adverseActionAllowed: false,
      manualReviewRequired: true,
    },
    flags: [
      {
        id: "frf-1",
        organizationId: "org_a",
        ruleId: "rule-1",
        signalType: "DUPLICATE_START",
        subjectType: "SESSION",
        subjectId: "TX-1",
        operationRef: "op-1",
        explanation: "Duplicate start detected",
        evidenceRedacted: "[REDACTED]",
        reviewStatus: "QUEUED",
        reviewerUserId: null,
        reviewDecision: null,
        reviewNote: null,
        createdAt: "2026-12-02T06:00:00Z",
        reviewedAt: null,
        adverseActionApplied: false,
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(FraudRiskQueueView, { model }));
  assert.match(html, /Risk review/);
  assert.match(html, /AdverseActionMode is DISABLED/);
  assert.match(html, /Duplicate start detected/);
  assert.match(html, /DUPLICATE START|Duplicate start/i);
});

test("FraudRiskQueueView distinguishes empty from unavailable", () => {
  const emptyHtml = renderToStaticMarkup(
    React.createElement(FraudRiskQueueView, {
      model: buildFraudRiskModel({
        state: "live",
        status: {
          adverseActionMode: "DISABLED",
          adverseActionAllowed: false,
          manualReviewRequired: true,
        },
        flags: [],
      }),
    }),
  );
  assert.match(emptyHtml, /No fraud risk flags/);

  const unavailableHtml = renderToStaticMarkup(
    React.createElement(FraudRiskQueueView, {
      model: buildFraudRiskModel({
        state: "unavailable",
        message: "Operations API is not configured.",
      }),
    }),
  );
  assert.match(unavailableHtml, /Unable to load risk queue/);
});
