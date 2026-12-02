import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const srcDir = path.resolve(new URL("../src", import.meta.url).pathname);
const cache = new Map();

function resolveTs(absBaseWithoutExt) {
  for (const ext of [".ts", ".tsx"]) {
    const candidate = `${absBaseWithoutExt}${ext}`;
    if (statSync(candidate, { throwIfNoEntry: false })) return candidate;
  }
  throw new Error(`Unable to resolve ${absBaseWithoutExt}`);
}

function loadModule(relPath) {
  const absPath = path.resolve(srcDir, relPath);
  if (cache.has(absPath)) return cache.get(absPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))),
      );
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

const policy = loadModule("lib/geospatial-policy.ts");

test("geospatial gates refuse map-tile and commercial echoes", () => {
  const interpreted = policy.interpretGeospatialGate({
    mapProviderMode: "LICENSED",
    licensedMapTiles: true,
    commercialActivationWired: true,
  });
  assert.equal(interpreted.mapProviderMode, "DISABLED");
  assert.equal(interpreted.licensedMapTiles, false);
  assert.equal(interpreted.commercialActivationWired, false);
  assert.equal(policy.mayRenderLicensedMapTiles(), false);
});

test("coordinate pairs require both known or both unknown", () => {
  assert.deepEqual(policy.validateCoordinatePair(null, null), {
    ok: true,
    kind: "unknown",
  });
  assert.deepEqual(policy.validateCoordinatePair(6.9, 79.8), {
    ok: true,
    kind: "known",
  });
  assert.equal(policy.validateCoordinatePair(6.9, null).ok, false);
  assert.equal(policy.validateCoordinatePair(91, 79.8).ok, false);
});
