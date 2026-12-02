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

const { buildGeospatialModel } = loadModule("lib/geospatial-model.ts");

test("geospatial model keeps map tiles disabled and preserves unknown coordinates", () => {
  const model = buildGeospatialModel({
    state: "live",
    gate: {
      mapProviderMode: "LICENSED",
      licensedMapTiles: true,
      commercialActivationWired: true,
    },
    sites: [
      {
        id: "site_b",
        organizationId: "org_a",
        name: "Beta Site",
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
      {
        id: "site_a",
        organizationId: "org_a",
        name: "Alpha Site",
        status: "ACTIVE",
        latitude: 6.9271,
        longitude: 79.8612,
        coordinateSource: "OPERATOR",
        coordinatesVerifiedAt: null,
        timezone: "Asia/Colombo",
        entranceInstructions: null,
        amenitiesJson: null,
        accessibilityStatus: "UNKNOWN",
        metadataVersion: 2,
        createdAt: "2026-12-01T00:00:00Z",
      },
    ],
  });

  assert.equal(model.availability, "live");
  assert.equal(model.gate.licensedMapTiles, false);
  assert.equal(model.gate.mapProviderMode, "DISABLED");
  assert.equal(model.mapTilesHonest, false);
  assert.equal(model.siteCount, 2);
  assert.equal(model.knownCoordinateCount, 1);
  assert.equal(model.unknownCoordinateCount, 1);
  assert.equal(model.items[0].id, "site_a");
  assert.equal(model.items[1].coordinateKind, "unknown");
});
