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

const policy = loadModule("lib/micromobility-policy.ts");

test("micromobility battery swap stays disabled", () => {
  assert.equal(policy.BATTERY_SWAP_MODE, "DISABLED");
  assert.equal(policy.mayActivateBatterySwap(), false);
  assert.equal(policy.isMicromobilityClass("TWO_WHEELER"), true);
  assert.equal(policy.isMicromobilityClass("PASSENGER_CAR"), false);
});

test("gate interpretation refuses enabled battery-swap echoes", () => {
  const interpreted = policy.interpretMicromobilityStatus({
    batterySwapMode: "ENABLED",
    batterySwapAllowed: true,
    profileRegistrationAllowed: true,
  });
  assert.equal(interpreted.batterySwapMode, "DISABLED");
  assert.equal(interpreted.batterySwapAllowed, false);
  assert.equal(interpreted.batterySwapClaimed, false);
  assert.equal(interpreted.profileRegistrationAllowed, true);
  assert.match(interpreted.detail, /DISABLED/i);
});
