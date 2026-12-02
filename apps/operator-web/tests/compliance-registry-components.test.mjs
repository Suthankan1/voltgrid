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

const { buildComplianceRegistryModel } = loadModule("lib/compliance-registry-model.ts");
const { ComplianceRegistryView } = loadModule(
  "components/compliance/compliance-registry-view.tsx",
);

test("ComplianceRegistryView renders records with counsel unverified banner", () => {
  const model = buildComplianceRegistryModel({
    state: "live",
    status: {
      counselVerificationMode: "UNVERIFIED_BY_DEFAULT",
      counselVerifiedSourcesPresent: false,
      commercialActivationAllowedByDefault: false,
      registryReadsAllowed: true,
    },
    records: [
      {
        id: "rec-1",
        organizationId: "org_a",
        siteId: null,
        stationId: null,
        authorityType: "EMSP_LICENSE",
        issuer: "PUCSL",
        evidenceReference: "ev-1",
        legalSourceId: "src-1",
        legalSourceCounselVerified: false,
        effectiveFrom: "2026-01-01",
        expiresAt: null,
        reviewStatus: "ACTIVE",
        reviewerId: null,
        version: 1,
        supersedesId: null,
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
    activation: {
      allowed: false,
      reasonCode: "UNVERIFIED_LEGAL_SOURCE",
      detail: "Counsel unverified",
    },
  });
  const html = renderToStaticMarkup(React.createElement(ComplianceRegistryView, { model }));
  assert.match(html, /Compliance registry/);
  assert.match(html, /Counsel and activation gates/);
  assert.match(html, /UNVERIFIED_BY_DEFAULT/);
  assert.match(html, /rec-1/);
  assert.match(html, /Commercial activation/);
  assert.match(html, /Withheld/);
});
