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

const { buildV2gModel } = loadModule("lib/v2g-model.ts");

test("needs-site when status loads without siteId", () => {
  const model = buildV2gModel({
    state: "live",
    status: {
      activationMode: "DISABLED",
      gridExportAllowed: false,
      bidirectionalDispatchAllowed: false,
      optInRecordingAllowed: true,
    },
    siteId: null,
    enrollments: [],
  });
  assert.equal(model.availability, "needs-site");
  assert.equal(model.gate.gridExportAllowed, false);
});

test("live enrollments keep export disabled and claims false", () => {
  const model = buildV2gModel({
    state: "live",
    status: {
      activationMode: "ENABLED",
      gridExportAllowed: true,
      bidirectionalDispatchAllowed: true,
      optInRecordingAllowed: true,
    },
    siteId: "site-1",
    enrollments: [
      {
        id: "enr-1",
        organizationId: "org_a",
        siteId: "site-1",
        stationId: "ST-1",
        evseId: 1,
        vehicleId: "veh-1",
        utilityProgramId: "util-a",
        vehicleCompatible: true,
        evseCompatible: true,
        protocolSupportsBidirectional: true,
        driverOptIn: true,
        exportLimitWatts: 5000,
        plannedExportWatts: 2000,
        status: "OPT_IN_RECORDED",
        gridExportAuthorized: true,
        rationale: "Sandbox enrollment",
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.gate.activationMode, "DISABLED");
  assert.equal(model.gate.gridExportAllowed, false);
  assert.equal(model.items[0].gridExportAuthorizedHonest, false);
  assert.equal(model.items[0].withinLimit, true);
});
