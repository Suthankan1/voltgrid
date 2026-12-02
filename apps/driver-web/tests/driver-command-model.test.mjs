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

const model = loadModule("lib/driver-command-model.ts");
const api = loadModule("lib/driver-command-api.ts");

test("command chrome keeps live submit blocked", () => {
  const chrome = model.buildDriverCommandChromeModel({
    stationId: "STA-1",
    evseId: 2,
    ownedSessionTransactionId: "tx-1",
  });
  assert.equal(chrome.liveActionsAllowed, false);
  assert.equal(chrome.maySubmitLive, false);
  assert.equal(chrome.liveRemoteStartStopGate, false);
  assert.equal(chrome.defaults.stationId, "STA-1");
  assert.equal(chrome.defaults.evseId, 2);
  assert.match(chrome.evaluateHint, /SIMULATOR ACCEPTED/);
  assert.match(chrome.evaluateHint, /CommercialActivationGate/);
});

test("SIMULATOR ACCEPTED presents sandbox observe without live claim", () => {
  const presentation = model.presentDriverCommandDecision({
    disposition: "ACCEPTED_FOR_DISPATCH",
    dispatchMode: "SIMULATOR",
    action: "RequestStartTransaction",
    stationId: "STA-1",
    evseId: 1,
    idempotencyKey: "k1",
    commandId: "11111111-1111-1111-1111-111111111111",
    detail: "SIMULATOR dispatch accepted",
    dispatched: true,
  });
  assert.equal(presentation.mayObserveAsLive, false);
  assert.equal(presentation.mayObserveAsSimulator, true);
  assert.equal(presentation.liveActionsAllowed, false);
  assert.equal(presentation.statusTone, "simulator");
  assert.equal(presentation.commandId, "11111111-1111-1111-1111-111111111111");
  assert.match(presentation.headline, /not physical LIVE/);
});

test("suspicious LIVE/ENABLED ACCEPTED is refused as DISABLED", () => {
  const presentation = model.presentDriverCommandDecision({
    disposition: "ACCEPTED_FOR_DISPATCH",
    dispatchMode: "ENABLED",
    action: "RequestStartTransaction",
    stationId: "STA-1",
    evseId: 1,
    idempotencyKey: "k2",
    commandId: "cmd-live",
    detail: "should never surface as live",
    dispatched: true,
  });
  assert.equal(presentation.mayObserveAsLive, false);
  assert.equal(presentation.mayObserveAsSimulator, false);
  assert.equal(presentation.disposition, "DENIED_LIVE_HARDWARE_DISABLED");
  assert.equal(presentation.commandId, null);
});

test("evaluate helpers are exported for server actions", () => {
  assert.equal(typeof api.evaluateDriverStartTransaction, "function");
  assert.equal(typeof api.evaluateDriverStopTransaction, "function");
  assert.equal(typeof api.resolveStationGraphQlEndpoint, "function");
});
