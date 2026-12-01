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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/vehicle-compatibility-policy.ts");

test("verified catalogue and charge claims stay gated", () => {
  assert.equal(policy.VEHICLE_CATALOGUE_MODE, "UNVERIFIED_ONLY");
  assert.equal(policy.mayUseVerifiedCatalogue(), false);
  assert.equal(policy.mayClaimChargeCurveOrRange(), false);
});

test("compatibility decisions match server rules", () => {
  assert.equal(
    policy.evaluateCompatibility({
      vehicleConnectorStandard: "CCS2",
      vehiclePowerType: "DC",
      evseConnectorStandard: "CCS2",
      evsePowerType: "DC",
    }),
    "COMPATIBLE"
  );
  assert.equal(
    policy.evaluateCompatibility({
      vehicleConnectorStandard: "CCS2",
      vehiclePowerType: "DC",
      evseConnectorStandard: "TYPE2",
      evsePowerType: "AC",
    }),
    "INCOMPATIBLE"
  );
  assert.equal(
    policy.evaluateCompatibility({
      vehicleConnectorStandard: "CCS2",
      vehiclePowerType: "DC",
      evseConnectorStandard: "CCS2",
      evsePowerType: null,
    }),
    "UNKNOWN"
  );
  assert.equal(policy.evaluateCompatibility({}), "UNKNOWN");
});
