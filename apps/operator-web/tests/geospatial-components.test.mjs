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

const { buildGeospatialModel } = loadModule("lib/geospatial-model.ts");
const { GeospatialView } = loadModule("components/sites/geospatial-view.tsx");

test("GeospatialView surfaces fail-closed map tiles and site inventory", () => {
  const model = buildGeospatialModel({
    state: "live",
    gate: {
      mapProviderMode: "DISABLED",
      licensedMapTiles: false,
      commercialActivationWired: false,
    },
    sites: [
      {
        id: "site_1",
        organizationId: "org_a",
        name: "Colombo Hub",
        status: "ACTIVE",
        latitude: null,
        longitude: null,
        coordinateSource: null,
        coordinatesVerifiedAt: null,
        timezone: null,
        entranceInstructions: null,
        amenitiesJson: null,
        accessibilityStatus: "UNKNOWN",
        metadataVersion: 1,
        createdAt: "2026-12-01T00:00:00Z",
      },
    ],
  });
  const html = renderToStaticMarkup(React.createElement(GeospatialView, { model }));
  assert.match(html, /Site geospatial/);
  assert.match(html, /licensedMapTiles=false/);
  assert.match(html, /mapProviderMode=/);
  assert.match(html, /Colombo Hub/);
  assert.match(html, /Unknown \(both null\)/);
  assert.match(html, /Licensed map tiles/);
  assert.match(html, /Disabled/);
});
