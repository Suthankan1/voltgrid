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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/sla-analytics-policy.ts");

test("interpretSlaAnalyticsStatus stays fail-closed for public claims", () => {
  const honest = policy.interpretSlaAnalyticsStatus({
    publicUptimeClaimMode: "DISABLED",
    publicUptimeClaimAllowed: false,
    zeroDenominatorCountsAsPerfect: false,
  });
  assert.equal(honest.publicUptimeClaimAllowed, false);
  assert.equal(honest.claimModeLabel, "DISABLED");

  const suspicious = policy.interpretSlaAnalyticsStatus({
    publicUptimeClaimMode: "ENABLED",
    publicUptimeClaimAllowed: true,
    zeroDenominatorCountsAsPerfect: true,
  });
  assert.equal(suspicious.publicUptimeClaimAllowed, false);
  assert.equal(suspicious.zeroDenominatorCountsAsPerfect, false);
});

test("public uptime claims stay disabled and zero denom is null", () => {
  assert.equal(policy.PUBLIC_UPTIME_CLAIM_MODE, "DISABLED");
  assert.equal(policy.mayPublishPublicUptimeClaim({ insufficientData: false, denominator: 10 }), false);
  assert.equal(policy.ratioOrNull(0, 0), null);
  assert.equal(policy.ratioOrNull(8, 10), 8000);
});
