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

const policy = loadModule("lib/v2g-policy.ts");

test("v2g activation stays disabled with eligibility rules", () => {
  assert.equal(policy.V2G_ACTIVATION_MODE, "DISABLED");
  assert.equal(policy.mayAuthorizeGridExport(), false);
  assert.equal(policy.mayDispatchBidirectionalSession(), false);
  assert.equal(policy.exportWithinLimit(2000, 5000), true);
  assert.equal(policy.exportWithinLimit(9000, 5000), false);
  assert.equal(
    policy.enrollmentEligible({
      driverOptIn: true,
      vehicleCompatible: true,
      evseCompatible: true,
      protocolSupportsBidirectional: true,
    }),
    true
  );
});

test("gate interpretation refuses enabled export and dispatch echoes", () => {
  const interpreted = policy.interpretV2gStatus({
    activationMode: "ENABLED",
    gridExportAllowed: true,
    bidirectionalDispatchAllowed: true,
    optInRecordingAllowed: true,
  });
  assert.equal(interpreted.activationMode, "DISABLED");
  assert.equal(interpreted.gridExportAllowed, false);
  assert.equal(interpreted.bidirectionalDispatchAllowed, false);
  assert.equal(interpreted.optInRecordingAllowed, true);
  assert.match(interpreted.detail, /DISABLED/i);
});

