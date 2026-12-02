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

const { buildMicromobilityModel } = loadModule("lib/micromobility-model.ts");
const { MicromobilityView } = loadModule("components/energy/micromobility-view.tsx");

test("MicromobilityView renders live capabilities with battery swap disabled banner", () => {
  const model = buildMicromobilityModel({
    state: "live",
    status: {
      batterySwapMode: "DISABLED",
      batterySwapAllowed: false,
      profileRegistrationAllowed: true,
    },
    stationId: "ST-1",
    evseId: 1,
    capabilities: [
      {
        id: "cap-1",
        organizationId: "org_a",
        stationId: "ST-1",
        evseId: 1,
        supportedVehicleClass: "TWO_WHEELER",
        connectorType: "TYPE2",
        supportsCharging: true,
        supportsBatterySwap: false,
        capabilitySource: "OPERATOR",
        verifiedAt: null,
        status: "ACTIVE",
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(MicromobilityView, { model }));
  assert.match(html, /Micromobility/);
  assert.match(html, /Micromobility gates/);
  assert.match(html, /DISABLED/);
  assert.match(html, /cap-1/);
  assert.match(html, /Battery swap/);
});
