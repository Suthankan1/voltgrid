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
      const cleaned = id.replace(/\.tsx?$/, "");
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), cleaned))),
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

const { buildMicromobilityModel } = loadModule("lib/micromobility-model.ts");

test("needs-evse when status loads without station/evse", () => {
  const model = buildMicromobilityModel({
    state: "live",
    status: {
      batterySwapMode: "DISABLED",
      batterySwapAllowed: false,
      profileRegistrationAllowed: true,
    },
    capabilities: [],
    stationId: null,
    evseId: null,
  });
  assert.equal(model.availability, "needs-evse");
  assert.equal(model.gate.batterySwapAllowed, false);
});

test("live capabilities keep battery swap disabled", () => {
  const model = buildMicromobilityModel({
    state: "live",
    status: {
      batterySwapMode: "ENABLED",
      batterySwapAllowed: true,
      profileRegistrationAllowed: true,
    },
    stationId: "ST-1",
    evseId: 1,
    capabilities: [
      {
        id: "cap-1",
        organizationId: "org",
        stationId: "ST-1",
        evseId: 1,
        supportedVehicleClass: "TWO_WHEELER",
        connectorType: "TYPE2",
        supportsCharging: true,
        supportsBatterySwap: true,
        capabilitySource: "OPERATOR",
        verifiedAt: "2026-12-02T00:00:00Z",
        status: "ACTIVE",
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.capabilityCount, 1);
  assert.equal(model.gate.batterySwapMode, "DISABLED");
  assert.equal(model.gate.batterySwapAllowed, false);
  assert.equal(model.items[0].supportsBatterySwapHonest, false);
  assert.equal(model.items[0].createdAt, "2026-12-02T00:00:00Z");
});
