import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);
const cache = new Map();

function resolveTs(absBaseWithoutExt) {
  for (const ext of [".ts", ".tsx"]) {
    const candidate = `${absBaseWithoutExt}${ext}`;
    if (statSync(candidate, { throwIfNoEntry: false })) return candidate;
  }
  throw new Error(`Unable to resolve ${absBaseWithoutExt}`);
}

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
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadTs(path.relative(libDir, resolveTs(path.resolve(path.dirname(absPath), id))));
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

const policy = loadTs("offline-resilience-policy.ts");
const model = loadTs("offline-resilience-model.ts");

test("gate interpretation fail-closes offline start and remote while offline", () => {
  const interpreted = policy.interpretOfflineResilienceStatus({
    chargerOfflineCapabilityMode: "ENABLED",
    liveHardwareDispatchMode: "ENABLED",
    universalOfflineStartAllowed: true,
    remoteCommandWhileOfflineAllowed: true,
    localOfflineAuthorizationAllowed: true,
  });
  assert.equal(interpreted.chargerOfflineCapabilityMode, "DISABLED");
  assert.equal(interpreted.liveHardwareDispatchMode, "DISABLED");
  assert.equal(interpreted.universalOfflineStartAllowed, false);
  assert.equal(interpreted.remoteCommandWhileOfflineAllowed, false);
  assert.equal(interpreted.localOfflineAuthorizationAllowed, false);
});

test("disposition flags never claim offline start or definitive billing", () => {
  const flags = policy.dispositionDisplayFlags({
    allowUniversalOfflineStart: true,
    allowRemoteCommandDispatch: true,
    billingPosture: "QUEUE_RECONCILIATION_CANDIDATE",
  });
  assert.equal(flags.offlineStartClaimed, false);
  assert.equal(flags.remoteWhileOfflineClaimed, false);
  assert.equal(flags.definitiveBillingClaimed, false);
  assert.match(flags.billingLabel, /reconciliation/i);
});

test("presentation model keeps gates disabled on live snapshot", () => {
  const presentation = model.buildOfflineResilienceModel({
    state: "live",
    status: {
      chargerOfflineCapabilityMode: "DISABLED",
      liveHardwareDispatchMode: "DISABLED",
      universalOfflineStartAllowed: false,
      remoteCommandWhileOfflineAllowed: false,
      localOfflineAuthorizationAllowed: false,
    },
    disposition: {
      markPendingCommandUncertain: true,
      queueReconciliationCandidate: true,
      allowRemoteCommandDispatch: false,
      allowUniversalOfflineStart: false,
      billingPosture: "QUEUE_RECONCILIATION_CANDIDATE",
      detail: "PENDING disconnect stays uncertain.",
    },
    probeCommandStatus: "PENDING",
    gateInterpretation: policy.interpretOfflineResilienceStatus({
      chargerOfflineCapabilityMode: "DISABLED",
      liveHardwareDispatchMode: "DISABLED",
      universalOfflineStartAllowed: false,
      remoteCommandWhileOfflineAllowed: false,
      localOfflineAuthorizationAllowed: false,
    }),
  });
  assert.equal(presentation.availability, "live");
  assert.equal(presentation.gate.universalOfflineStartAllowed, false);
  assert.equal(presentation.disposition?.offlineStartClaimed, false);
  assert.equal(presentation.disposition?.definitiveBillingClaimed, false);
  assert.equal(presentation.probeCommandStatus, "PENDING");
});
