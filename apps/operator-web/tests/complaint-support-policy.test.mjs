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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => (id.startsWith("./") ? loadTs(`${id.slice(2)}.ts`) : require(id));
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadTs("complaint-support-policy.ts");

test("interpretComplaintSupportStatus stays fail-closed", () => {
  const honest = policy.interpretComplaintSupportStatus({
    partnerIntegrationMode: "DISABLED", messagingMode: "DISABLED", messagingEnabled: false,
    slaPolicyMode: "DISABLED", slaVerificationStatus: "UNVERIFIED_BY_COUNSEL", slaTimersEnabled: false,
  });
  assert.equal(honest.messagingEnabled, false);
  assert.equal(honest.slaTimersEnabled, false);

  const suspicious = policy.interpretComplaintSupportStatus({
    partnerIntegrationMode: "LIVE", messagingMode: "LIVE", messagingEnabled: true,
    slaPolicyMode: "ENFORCED", slaVerificationStatus: "VERIFIED", slaTimersEnabled: true,
  });
  assert.equal(suspicious.messagingEnabled, false);
  assert.equal(suspicious.slaTimersEnabled, false);
  assert.equal(suspicious.status.slaVerificationStatus, "UNVERIFIED_BY_COUNSEL");
  assert.match(suspicious.detail, /DISABLED|UNVERIFIED/);
});
