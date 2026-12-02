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

function loadTs(relPath) {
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
      const target = path.resolve(path.dirname(absPath), id);
      const file = statSync(`${target}.ts`, { throwIfNoEntry: false })
        ? `${target}.ts`
        : `${target}.tsx`;
      return loadTs(path.relative(srcDir, file));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadTs("lib/complaint-support-policy.ts");

test("complaint SLA and messaging stay DISABLED", () => {
  assert.equal(policy.ComplaintSlaPolicyMode.DISABLED, "DISABLED");
  assert.equal(policy.ComplaintMessagingMode.DISABLED, "DISABLED");
  assert.equal(policy.PartnerIntegrationMode.DISABLED, "DISABLED");
  assert.equal(policy.mayDisplayComplaintSlaTimers(), false);
  assert.equal(policy.maySendComplaintMessages(), false);
});

test("interpretComplaintSupportStatus mirrors fail-closed gates", () => {
  const interpreted = policy.interpretComplaintSupportStatus({
    partnerIntegrationMode: "DISABLED",
    messagingMode: "DISABLED",
    messagingEnabled: false,
    slaPolicyMode: "DISABLED",
    slaVerificationStatus: "UNVERIFIED_BY_COUNSEL",
    slaTimersEnabled: false,
  });
  assert.equal(interpreted.partnerDisabled, true);
  assert.equal(interpreted.messagingDisabled, true);
  assert.equal(interpreted.slaTimersDisabled, true);
  assert.equal(interpreted.counselUnverified, true);
});
