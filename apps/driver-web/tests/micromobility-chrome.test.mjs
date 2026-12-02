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
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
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

const policy = loadModule("lib/micromobility-profile-policy.ts");
const chrome = loadModule("lib/micromobility-chrome.ts");
const gates = loadModule("lib/micromobility-policy.ts");

test("status interpretation fail-closes battery swap even if server allows", () => {
  const interpreted = policy.interpretMicromobilityStatus({
    batterySwapMode: "ENABLED",
    batterySwapAllowed: true,
    profileRegistrationAllowed: true,
  });
  assert.equal(interpreted.batterySwapMode, "DISABLED");
  assert.equal(interpreted.batterySwapAllowed, false);
  assert.equal(interpreted.batterySwapClaimed, false);
  assert.equal(interpreted.profileRegistrationAllowed, true);
  assert.match(interpreted.detail, /passenger-car/i);
  assert.equal(gates.mayActivateBatterySwap(), false);
});

test("chrome model unavailable keeps swap claims off", () => {
  const model = chrome.buildMicromobilityChromeModel({
    state: "unavailable",
    message: "Station API is not configured.",
    interpretation: policy.interpretMicromobilityStatus(null),
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.batterySwapAllowed, false);
  assert.equal(model.batterySwapClaimed, false);
  assert.equal(model.batterySwapMode, "DISABLED");
});

test("chrome model live keeps TWO_WHEELER/THREE_WHEELER and swap gated", () => {
  const model = chrome.buildMicromobilityChromeModel({
    state: "live",
    status: {
      batterySwapMode: "DISABLED",
      batterySwapAllowed: false,
      profileRegistrationAllowed: true,
    },
    interpretation: policy.interpretMicromobilityStatus({
      batterySwapMode: "DISABLED",
      batterySwapAllowed: false,
      profileRegistrationAllowed: true,
    }),
  });
  assert.equal(model.availability, "live");
  assert.deepEqual(model.vehicleClasses, ["TWO_WHEELER", "THREE_WHEELER"]);
  assert.equal(model.batterySwapAllowed, false);
  assert.equal(model.batterySwapClaimed, false);
  assert.equal(model.profileRegistrationAllowed, true);
});
