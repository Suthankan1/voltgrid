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

const { buildPrivacyRetentionModel } = loadModule("lib/privacy-retention-model.ts");
const { PrivacyRetentionView } = loadModule("components/admin/privacy-retention-view.tsx");

test("PrivacyRetentionView renders dry-run with purge disabled banner", () => {
  const model = buildPrivacyRetentionModel({
    state: "live",
    status: {
      counselVerificationMode: "UNVERIFIED_BY_COUNSEL",
      destructivePersonalDataPurgeAllowed: false,
      dryRunAllowed: true,
      inventoryDocumented: true,
    },
    dryRun: {
      organizationId: "org_a",
      dataset: "PUBLISHED_OUTBOX_EVENTS",
      retentionWindowHours: 720,
      candidateCount: 2,
      rowsDeleted: false,
      note: "Count-only dry-run; destructive personal-data purge stays DISABLED",
    },
  });
  const html = renderToStaticMarkup(React.createElement(PrivacyRetentionView, { model }));
  assert.match(html, /Privacy retention/);
  assert.match(html, /Counsel and purge gates/);
  assert.match(html, /UNVERIFIED_BY_COUNSEL/);
  assert.match(html, /PUBLISHED_OUTBOX_EVENTS/);
  assert.match(html, /Destructive purge/);
  assert.match(html, /Disabled/);
});
