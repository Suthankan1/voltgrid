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
      const target = path.resolve(path.dirname(absPath), id);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/connectivity-resilience-policy.ts");
const gates = loadModule("lib/driver-feature-gates.ts");
const offline = loadModule("lib/offline-shell-policy.ts");

test("charger offline capability stays disabled and distinct from shell cache", () => {
  assert.equal(policy.currentChargerOfflineCapabilityMode(), "DISABLED");
  assert.equal(gates.isFeatureEnabled("chargerOfflineAuthorization"), false);
  assert.equal(gates.isFeatureEnabled("universalOfflineStart"), false);
  assert.equal(policy.mayAttemptOfflineStart(), false);
  assert.equal(policy.shellMayCache("shell-static"), true);
  assert.equal(policy.shellMayCache("financial"), false);
  assert.equal(offline.mayCacheOffline("financial"), false);
  assert.equal(policy.shellMayClaimAvailabilityOffline(), false);
});

test("live remote commands are denied while app or station is offline", () => {
  assert.equal(
    policy.maySubmitLiveRemoteCommandWhileDisconnected({
      appOnline: false,
      stationReachable: true,
    }),
    false
  );
  assert.equal(
    policy.maySubmitLiveRemoteCommandWhileDisconnected({
      appOnline: true,
      stationReachable: false,
    }),
    false
  );
  assert.equal(
    policy.maySubmitLiveRemoteCommandWhileDisconnected({
      appOnline: true,
      stationReachable: true,
    }),
    false
  );
});
