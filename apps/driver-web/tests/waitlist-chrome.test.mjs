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

const policy = loadModule("lib/waitlist-profile-policy.ts");
const chrome = loadModule("lib/waitlist-chrome.ts");

test("gate interpretation fail-closes guaranteed start", () => {
  const interpreted = policy.interpretWaitlistGateStatus({
    guaranteedStartTimeMode: "ENABLED",
    guaranteedStartEnabled: true,
    minEtaSamples: 5,
    etaAlwaysUncertain: false,
  });
  assert.equal(interpreted.guaranteedStartTimeMode, "DISABLED");
  assert.equal(interpreted.guaranteedStartEnabled, false);
  assert.equal(interpreted.guaranteedStartClaimed, false);
  assert.equal(interpreted.etaAlwaysUncertain, true);
});

test("entry flags keep ETA uncertain and never claim guaranteed start", () => {
  const flags = policy.waitlistEntryDisplayFlags({
    id: "w1",
    organizationId: "org",
    driverSubjectId: "drv",
    stationId: "st",
    evseId: 1,
    position: 2,
    status: "WAITING",
    expiresAt: "t",
    etaSeconds: 120,
    etaSampleSize: 99,
    etaUncertain: false,
    guaranteedStartClaimed: true,
  });
  assert.equal(flags.etaUncertain, true);
  assert.equal(flags.guaranteedStartClaimed, false);
  assert.match(flags.etaLabel, /uncertain/i);
});

test("chrome model unconfigured without EVSE target", () => {
  const model = chrome.buildWaitlistChromeModel({
    state: "live",
    gate: {
      guaranteedStartTimeMode: "DISABLED",
      guaranteedStartEnabled: false,
      minEtaSamples: 5,
      etaAlwaysUncertain: true,
    },
    entries: [],
    target: null,
    gateInterpretation: policy.interpretWaitlistGateStatus({
      guaranteedStartTimeMode: "DISABLED",
      guaranteedStartEnabled: false,
      minEtaSamples: 5,
      etaAlwaysUncertain: true,
    }),
    interpretation: policy.interpretWaitlistEntries([]),
  });
  assert.equal(model.availability, "unconfigured");
  assert.equal(model.guaranteedStartClaimed, false);
});

test("chrome model live list keeps claims off", () => {
  const entry = {
    id: "w1",
    organizationId: "org",
    driverSubjectId: "drv",
    stationId: "st-1",
    evseId: 2,
    position: 1,
    status: "WAITING",
    expiresAt: "2026-12-02T12:00:00Z",
    etaSeconds: 300,
    etaSampleSize: 2,
    etaUncertain: true,
    guaranteedStartClaimed: false,
  };
  const model = chrome.buildWaitlistChromeModel({
    state: "live",
    gate: {
      guaranteedStartTimeMode: "DISABLED",
      guaranteedStartEnabled: false,
      minEtaSamples: 5,
      etaAlwaysUncertain: true,
    },
    entries: [entry],
    target: { stationId: "st-1", evseId: 2 },
    gateInterpretation: policy.interpretWaitlistGateStatus({
      guaranteedStartTimeMode: "DISABLED",
      guaranteedStartEnabled: false,
      minEtaSamples: 5,
      etaAlwaysUncertain: true,
    }),
    interpretation: policy.interpretWaitlistEntries([entry]),
  });
  assert.equal(model.availability, "live");
  assert.equal(model.items[0].guaranteedStartClaimed, false);
  assert.equal(model.items[0].etaUncertain, true);
});

test("station queue selection accepts only a station and a positive GraphQL integer", () => {
  const { parseWaitlistTarget } = loadModule("lib/waitlist-api.ts");
  assert.deepEqual(parseWaitlistTarget(" ST-1 ", "2"), { stationId: "ST-1", evseId: 2 });
  for (const value of ["0", "-1", "1.5", "1e2", "2147483648", ["2"]]) {
    assert.equal(parseWaitlistTarget("ST", value), null);
  }
});
