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

const policy = loadTs("offline-id-token-policy.ts");
const model = loadTs("offline-id-token-model.ts");

test("interpret status fail-closes SendLocalList even if payload claims enabled", () => {
  const interpreted = policy.interpretOfflineIdTokenStatus({
    offlineLocalListMode: "ENABLED",
    sendLocalListEnabled: true,
    localListSyncAllowed: true,
    offlineIdTokenAuthorizationAllowed: true,
    commercialActivationWired: true,
  });
  assert.equal(interpreted.mode, "DISABLED");
  assert.equal(interpreted.sendLocalListEnabled, false);
  assert.equal(interpreted.localListSyncAllowed, false);
  assert.equal(interpreted.offlineIdTokenAuthorizationAllowed, false);
  assert.equal(interpreted.commercialActivationWired, false);
});

test("presentation model keeps gates disabled on live snapshot", () => {
  const presentation = model.buildOfflineIdTokenModel({
    state: "live",
    status: {
      offlineLocalListMode: "DISABLED",
      sendLocalListEnabled: false,
      localListSyncAllowed: false,
      offlineIdTokenAuthorizationAllowed: false,
      commercialActivationWired: false,
    },
    gateDetail: "disabled",
  });
  assert.equal(presentation.availability, "live");
  assert.equal(presentation.sendLocalListEnabled, false);
  assert.equal(presentation.offlineAuthorizeAllowed, false);
  assert.equal(presentation.commercialActivationWired, false);
  assert.equal(presentation.modeLabel, "DISABLED");
});
