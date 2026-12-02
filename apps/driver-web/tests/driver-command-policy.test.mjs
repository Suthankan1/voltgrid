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

const policy = loadModule("lib/driver-command-policy.ts");
const gates = loadModule("lib/driver-feature-gates.ts");
const api = loadModule("lib/driver-command-api.ts");

test("live remote command submission stays blocked", () => {
  assert.equal(gates.isFeatureEnabled("liveRemoteStartStop"), false);
  assert.equal(policy.currentLiveHardwareDispatchMode(), "DISABLED");
  assert.equal(policy.maySubmitLiveRemoteCommand(), false);
});

test("denied dispositions map to charging message keys", () => {
  assert.equal(
    policy.mapDeniedDispositionMessageKey("DENIED_LIVE_HARDWARE_DISABLED"),
    "charging.liveHardwareDisabled",
  );
  assert.equal(
    policy.mapDeniedDispositionMessageKey("DENIED_UNSUPPORTED_CAPABILITY"),
    "charging.startDenied",
  );
  assert.equal(
    policy.mapDeniedDispositionMessageKey("DENIED_FOREIGN_OR_MISSING_SESSION"),
    "charging.foreignSession",
  );
});

test("GraphQL decision payloads stay fail-closed while live gate is off", () => {
  const denied = policy.interpretDriverCommandDecision({
    disposition: "DENIED_LIVE_HARDWARE_DISABLED",
    dispatchMode: "DISABLED",
    action: "RequestStartTransaction",
    stationId: "STA-1",
    evseId: 1,
    idempotencyKey: "k1",
    commandId: null,
    detail: "live hardware dispatch mode is DISABLED",
    dispatched: false,
  });
  assert.equal(denied.mayObserveAsLive, false);
  assert.equal(denied.mayObserveAsSimulator, false);
  assert.equal(denied.messageKey, "charging.liveHardwareDisabled");

  const suspicious = policy.interpretDriverCommandDecision({
    disposition: "ACCEPTED_FOR_DISPATCH",
    dispatchMode: "ENABLED",
    action: "RequestStartTransaction",
    stationId: "STA-1",
    evseId: 1,
    idempotencyKey: "k2",
    commandId: "cmd-1",
    detail: "should never happen while gates off",
    dispatched: true,
  });
  assert.equal(suspicious.mayObserveAsLive, false);
  assert.equal(suspicious.mayObserveAsSimulator, false);
  assert.equal(suspicious.disposition, "DENIED_LIVE_HARDWARE_DISABLED");
  assert.equal(suspicious.messageKey, "charging.liveHardwareDisabled");
});

test("SIMULATOR ACCEPTED may be observed as sandbox success without live claim", () => {
  const sim = policy.interpretDriverCommandDecision({
    disposition: "ACCEPTED_FOR_DISPATCH",
    dispatchMode: "SIMULATOR",
    action: "RequestStartTransaction",
    stationId: "STA-1",
    evseId: 1,
    idempotencyKey: "k3",
    commandId: "11111111-1111-1111-1111-111111111111",
    detail: "SIMULATOR dispatch accepted",
    dispatched: true,
  });
  assert.equal(sim.mayObserveAsLive, false);
  assert.equal(sim.mayObserveAsSimulator, true);
  assert.equal(sim.disposition, "ACCEPTED_FOR_DISPATCH");
  assert.equal(sim.messageKey, "charging.acceptedForDispatch");
});

test("driver command API exports start/stop mutation helpers", () => {
  assert.equal(typeof api.driverRequestStartTransaction, "function");
  assert.equal(typeof api.driverRequestStopTransaction, "function");
});
