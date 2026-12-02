import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");

const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);
const cache = new Map();

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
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
    if (id.startsWith("./")) {
      return loadTs(`${id.slice(2)}.ts`);
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadTs("remote-command-capability-policy.ts");

test("validRemoteCommandCapabilityStatus accepts complete boolean payloads only", () => {
  assert.equal(
    policy.validRemoteCommandCapabilityStatus({
      startStopCapabilityGated: true,
      unlockEnabled: false,
      resetEnabled: false,
      changeAvailabilityEnabled: false,
      firmwareUpdateEnabled: false,
      commercialActivationWired: false,
    }),
    true,
  );
  assert.equal(policy.validRemoteCommandCapabilityStatus({ unlockEnabled: false }), false);
  assert.equal(policy.validRemoteCommandCapabilityStatus(null), false);
});

test("interpretRemoteCommandCapabilityStatus stays fail-closed for extended commands", () => {
  const honest = policy.interpretRemoteCommandCapabilityStatus({
    startStopCapabilityGated: true,
    unlockEnabled: false,
    resetEnabled: false,
    changeAvailabilityEnabled: false,
    firmwareUpdateEnabled: false,
    commercialActivationWired: false,
  });
  assert.equal(honest.extendedCommandsEnabled, false);
  assert.equal(honest.commercialActivationWired, false);
  assert.equal(honest.status.unlockEnabled, false);

  const suspicious = policy.interpretRemoteCommandCapabilityStatus({
    startStopCapabilityGated: false,
    unlockEnabled: true,
    resetEnabled: true,
    changeAvailabilityEnabled: true,
    firmwareUpdateEnabled: true,
    commercialActivationWired: true,
  });
  assert.equal(suspicious.extendedCommandsEnabled, false);
  assert.equal(suspicious.status.unlockEnabled, false);
  assert.equal(suspicious.status.commercialActivationWired, false);
  assert.equal(suspicious.status.startStopCapabilityGated, true);
  assert.match(suspicious.detail, /DISABLED/);
});

test("missing payload withholds extended commands", () => {
  const missing = policy.interpretRemoteCommandCapabilityStatus(null);
  assert.equal(missing.extendedCommandsEnabled, false);
  assert.equal(missing.status.firmwareUpdateEnabled, false);
});
