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

const policy = loadTs("wallet-policy.ts");
const model = loadTs("wallet-model.ts");

test("interpretWalletStatus fail-closes even if payload claims live money", () => {
  const interpreted = policy.interpretWalletStatus({
    liveMode: "LIVE",
    liveMoneyMovementAllowed: true,
    sandboxLedgerAllowed: true,
  });
  assert.equal(interpreted.liveMode, "DISABLED");
  assert.equal(interpreted.liveMoneyMovementAllowed, false);
  assert.equal(interpreted.sandboxLedgerAllowed, true);
  assert.match(interpreted.detail, /DISABLED/);
});

test("accountDisplayFlags never claim live top-up or payout", () => {
  const flags = policy.accountDisplayFlags({
    id: "w1",
    organizationId: "org",
    ownerSubjectId: "owner",
    availableBalanceLkr: "100.00",
    heldBalanceLkr: "0.00",
    status: "ACTIVE",
    liveMoneyMovementAuthorized: true,
    note: "sandbox",
    version: 1,
    createdAt: "t0",
    updatedAt: "t1",
  });
  assert.equal(flags.liveMoneyMovementAuthorized, false);
  assert.equal(flags.liveTopUpClaimed, false);
  assert.equal(flags.livePayoutClaimed, false);
});

test("presentation model keeps live money disabled on live snapshot", () => {
  const presentation = model.buildWalletModel({
    state: "live",
    status: {
      liveMode: "DISABLED",
      liveMoneyMovementAllowed: false,
      sandboxLedgerAllowed: true,
    },
    account: {
      id: "w1",
      organizationId: "org",
      ownerSubjectId: "owner",
      availableBalanceLkr: "25.00",
      heldBalanceLkr: "5.00",
      status: "ACTIVE",
      liveMoneyMovementAuthorized: true,
      note: "sandbox only",
      version: 2,
      createdAt: "t0",
      updatedAt: "t1",
    },
    ownerSubjectId: "owner",
    gateDetail: "disabled",
  });
  assert.equal(presentation.availability, "live");
  assert.equal(presentation.liveMode, "DISABLED");
  assert.equal(presentation.liveMoneyMovementAllowed, false);
  assert.equal(presentation.account?.liveMoneyMovementAuthorized, false);
  assert.equal(presentation.account?.liveTopUpClaimed, false);
  assert.equal(presentation.account?.livePayoutClaimed, false);
});

test("unavailable snapshot preserves message without inventing account", () => {
  const presentation = model.buildWalletModel({
    state: "unavailable",
    message: "Station API is not configured.",
    ownerSubjectId: null,
    gateDetail: "disabled",
  });
  assert.equal(presentation.availability, "unavailable");
  assert.equal(presentation.errorMessage, "Station API is not configured.");
  assert.equal(presentation.account, null);
  assert.equal(presentation.liveMoneyMovementAllowed, false);
});
