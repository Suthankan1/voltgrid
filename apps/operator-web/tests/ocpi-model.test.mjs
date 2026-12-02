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
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      const cleaned = id.replace(/\.tsx?$/, "");
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), cleaned))),
      );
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

const { buildOcpiModel } = loadModule("lib/ocpi-model.ts");

test("empty handshakes keep live sync disabled", () => {
  const model = buildOcpiModel({
    state: "live",
    status: {
      activationMode: "DISABLED",
      targetVersion: "2.3",
      compatVersion: "2.2.1",
      livePartnerSyncAllowed: false,
      sandboxNegotiationAllowed: true,
      advertisedModules: ["credentials"],
    },
    handshakes: [],
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.gate.livePartnerSyncAllowed, false);
  assert.equal(model.gate.activationMode, "DISABLED");
});

test("live handshakes ignore authorized sync echoes", () => {
  const model = buildOcpiModel({
    state: "live",
    status: {
      activationMode: "ENABLED",
      targetVersion: "2.3",
      compatVersion: "2.2.1",
      livePartnerSyncAllowed: true,
      sandboxNegotiationAllowed: true,
      advertisedModules: ["locations", "tariffs"],
    },
    handshakes: [
      {
        id: "hs-1",
        organizationId: "org",
        role: "CPO",
        partnerPartyId: "LK*DEMO",
        targetVersion: "2.3",
        compat221Requested: true,
        tokenAFingerprintSha256: "abcd",
        tokenCFingerprintSha256: null,
        modulesAdvertised: ["locations"],
        modulesLiveEnabled: ["locations"],
        status: "SANDBOX_NEGOTIATED",
        liveSyncAuthorized: true,
        note: "sandbox",
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.handshakeCount, 1);
  assert.equal(model.gate.activationMode, "DISABLED");
  assert.equal(model.gate.livePartnerSyncAllowed, false);
  assert.equal(model.items[0].liveSyncAuthorizedHonest, false);
  assert.equal(model.items[0].liveModulesHonest, false);
  assert.equal(model.items[0].liveSyncAuthorizedClaim, true);
  assert.equal(model.items[0].tokenAFingerprint, "abcd");
});
