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

const { buildOcpiModel } = loadModule("lib/ocpi-model.ts");
const { OcpiView } = loadModule("components/integrations/ocpi-view.tsx");

test("OcpiView renders live handshakes with activation disabled banner", () => {
  const model = buildOcpiModel({
    state: "live",
    status: {
      activationMode: "DISABLED",
      targetVersion: "2.3",
      compatVersion: "2.2.1",
      livePartnerSyncAllowed: false,
      sandboxNegotiationAllowed: true,
      advertisedModules: ["credentials"],
    },
    handshakes: [
      {
        id: "hs-1",
        organizationId: "org_a",
        role: "CPO",
        partnerPartyId: "LK*DEMO",
        targetVersion: "2.3",
        compat221Requested: true,
        tokenAFingerprintSha256: "fp-aaaa",
        tokenCFingerprintSha256: null,
        modulesAdvertised: ["credentials", "versions"],
        modulesLiveEnabled: [],
        status: "SANDBOX_NEGOTIATED",
        liveSyncAuthorized: false,
        note: "sandbox",
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(OcpiView, { model }));
  assert.match(html, /OCPI readiness/);
  assert.match(html, /Activation gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /hs-1/);
  assert.match(html, /Live partner sync/);
  assert.match(html, /liveSync=false/);
});
