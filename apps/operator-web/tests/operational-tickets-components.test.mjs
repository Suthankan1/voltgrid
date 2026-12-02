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

const { buildOperationalTicketsModel } = loadModule(
  "lib/operational-tickets-model.ts",
);
const { TicketsTriageView } = loadModule(
  "components/tickets/tickets-triage-view.tsx",
);

test("TicketsTriageView renders live queue with fail-closed partner banner", () => {
  const model = buildOperationalTicketsModel({
    state: "live",
    partnerMode: {
      partnerIntegrationMode: "DISABLED",
      partnerBridgeEnabled: false,
      observabilityAutoIntakeEnabled: false,
    },
    tickets: [
      {
        id: "tkt-1",
        organizationId: "org_a",
        referenceCode: "OPS-2026-0001",
        source: "OPERATOR_REPORT",
        severity: "HIGH",
        status: "OPEN",
        stationId: "CP-1",
        transactionId: null,
        connectorKey: null,
        subject: "Charger offline after storm",
        details: null,
        ownerSubjectId: "user-1",
        assigneeSubjectId: null,
        version: 1,
        createdAt: "2026-12-02T06:00:00Z",
        updatedAt: "2026-12-02T06:05:00Z",
        resolvedAt: null,
        closedAt: null,
        partnerIntegrationMode: "DISABLED",
      },
    ],
  });

  const html = renderToStaticMarkup(
    React.createElement(TicketsTriageView, { model }),
  );
  assert.match(html, />Tickets</);
  assert.match(html, /PartnerIntegrationMode is DISABLED/);
  assert.match(html, /OPS-2026-0001/);
  assert.match(html, /Charger offline after storm/);
  assert.match(html, /href="\/stations\/CP-1\?returnTo=%2Ftickets"/);
});

test("TicketsTriageView distinguishes empty queue from API unavailability", () => {
  const emptyHtml = renderToStaticMarkup(
    React.createElement(TicketsTriageView, {
      model: buildOperationalTicketsModel({
        state: "live",
        partnerMode: {
          partnerIntegrationMode: "DISABLED",
          partnerBridgeEnabled: false,
          observabilityAutoIntakeEnabled: false,
        },
        tickets: [],
      }),
    }),
  );
  assert.match(emptyHtml, /No operational tickets/);

  const unavailableHtml = renderToStaticMarkup(
    React.createElement(TicketsTriageView, {
      model: buildOperationalTicketsModel({
        state: "unavailable",
        message: "Operations API is not configured.",
      }),
    }),
  );
  assert.match(unavailableHtml, /Unable to load tickets/);
  assert.match(unavailableHtml, /Operations API is not configured/);
});
