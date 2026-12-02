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

const policy = loadModule("lib/driver-shell-status-policy.ts");
const api = loadModule("lib/driver-shell-status-api.ts");

const honest = {
  liveRemoteStartStop: false,
  licensedPaymentCapture: false,
  licensedMapTiles: false,
  offlineSensitiveFinancialCache: false,
  nativeTranslationReviewComplete: false,
  chargerOfflineAuthorization: false,
  universalOfflineStart: false,
  shellRoutesDocumented: true,
};

test("validDriverShellStatus accepts complete boolean payloads only", () => {
  assert.equal(policy.validDriverShellStatus(honest), true);
  assert.equal(policy.validDriverShellStatus({ liveRemoteStartStop: false }), false);
  assert.equal(policy.validDriverShellStatus(null), false);
});

test("interpretDriverShellStatus stays fail-closed for live capabilities", () => {
  const ok = policy.interpretDriverShellStatus(honest);
  assert.equal(ok.liveCapabilitiesEnabled, false);
  assert.equal(ok.shellRoutesDocumented, true);
  assert.equal(ok.status.liveRemoteStartStop, false);
  assert.match(ok.detail, /DISABLED/);

  const suspicious = policy.interpretDriverShellStatus({
    ...honest,
    liveRemoteStartStop: true,
    licensedPaymentCapture: true,
    licensedMapTiles: true,
    offlineSensitiveFinancialCache: true,
    chargerOfflineAuthorization: true,
    universalOfflineStart: true,
  });
  assert.equal(suspicious.liveCapabilitiesEnabled, false);
  assert.equal(suspicious.status.liveRemoteStartStop, false);
  assert.equal(suspicious.status.licensedPaymentCapture, false);
  assert.equal(suspicious.status.offlineSensitiveFinancialCache, false);
  assert.match(suspicious.detail, /refusing/);
});

test("missing payload withholds live capabilities", () => {
  const missing = policy.interpretDriverShellStatus(null);
  assert.equal(missing.liveCapabilitiesEnabled, false);
  assert.equal(missing.status.universalOfflineStart, false);
  assert.equal(policy.mayCacheSensitiveFinancialFromShell(null), false);
});

test("getDriverShellStatus fails closed without org or endpoint", async () => {
  const missingOrg = await api.getDriverShellStatus("  ");
  assert.equal(missingOrg.state, "missing");
  assert.equal(missingOrg.status.liveRemoteStartStop, false);

  const prev = process.env.STATION_GRAPHQL_URL;
  delete process.env.STATION_GRAPHQL_URL;
  const unavailable = await api.getDriverShellStatus("org-1");
  assert.equal(unavailable.state, "unavailable");
  assert.match(unavailable.detail, /not configured/i);
  if (prev !== undefined) process.env.STATION_GRAPHQL_URL = prev;
});
