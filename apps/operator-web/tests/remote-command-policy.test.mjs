import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");

const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, require, mod);
  return mod.exports;
}

const {
  evaluateRemoteStart,
  evaluateRemoteStop,
  listStartEligibleConnectors,
  parseSupportedCommands,
} = loadTs("remote-command-policy.ts");

test("parseSupportedCommands rejects blank, malformed, and non-array payloads", () => {
  assert.equal(parseSupportedCommands(null).size, 0);
  assert.equal(parseSupportedCommands("").size, 0);
  assert.equal(parseSupportedCommands("{").size, 0);
  assert.equal(parseSupportedCommands('{"RequestStartTransaction":true}').size, 0);
  assert.deepEqual(
    [...parseSupportedCommands('["RequestStartTransaction","RequestStopTransaction"]')],
    ["RequestStartTransaction", "RequestStopTransaction"],
  );
});

test("remote start is fail-closed for offline, unknown capability, and non-fresh availability", () => {
  const capable = {
    evseId: 1,
    connectorId: 1,
    status: "AVAILABLE",
    supportedCommandsJson: '["RequestStartTransaction"]',
    definitivelyAvailable: true,
    statusFreshness: "FRESH",
  };

  assert.equal(evaluateRemoteStart({ stationOnline: true, connector: capable }).allowed, true);
  assert.equal(
    evaluateRemoteStart({ stationOnline: false, connector: capable }).allowed,
    false,
  );
  assert.equal(
    evaluateRemoteStart({
      stationOnline: true,
      connector: { ...capable, supportedCommandsJson: null },
    }).allowed,
    false,
  );
  assert.equal(
    evaluateRemoteStart({
      stationOnline: true,
      connector: { ...capable, definitivelyAvailable: false },
    }).allowed,
    false,
  );
  assert.equal(
    evaluateRemoteStart({
      stationOnline: true,
      connector: { ...capable, statusFreshness: "STALE" },
    }).allowed,
    false,
  );
});

test("remote stop requires online station, capability, and an active session", () => {
  const connectors = [
    {
      evseId: 1,
      connectorId: 1,
      status: "OCCUPIED",
      supportedCommandsJson: '["RequestStopTransaction"]',
    },
  ];
  assert.equal(
    evaluateRemoteStop({
      stationOnline: true,
      connectors,
      hasActiveSession: true,
    }).allowed,
    true,
  );
  assert.equal(
    evaluateRemoteStop({
      stationOnline: true,
      connectors,
      hasActiveSession: false,
    }).allowed,
    false,
  );
  assert.equal(
    evaluateRemoteStop({
      stationOnline: true,
      connectors: [{ ...connectors[0], supportedCommandsJson: "[]" }],
      hasActiveSession: true,
    }).allowed,
    false,
  );
});

test("listStartEligibleConnectors preserves per-connector decisions", () => {
  const listed = listStartEligibleConnectors({
    stationOnline: true,
    connectors: [
      {
        evseId: 1,
        connectorId: 1,
        status: "AVAILABLE",
        supportedCommandsJson: '["RequestStartTransaction"]',
        definitivelyAvailable: true,
        statusFreshness: "FRESH",
      },
      {
        evseId: 2,
        connectorId: 1,
        status: "AVAILABLE",
        supportedCommandsJson: null,
      },
    ],
  });
  assert.equal(listed[0].decision.allowed, true);
  assert.equal(listed[1].decision.allowed, false);
});
