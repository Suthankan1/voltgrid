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
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/gateway-policy.ts");

test("licensed gateway stays disabled with two options and no raw card storage", () => {
  assert.equal(policy.GATEWAY_LIVE_MODE, "DISABLED");
  assert.equal(policy.mayCallLiveProvider(), false);
  assert.equal(policy.mayCaptureLiveGatewayPayment(), false);
  assert.equal(policy.mayStoreRawCardData(), false);
  assert.deepEqual(policy.COMPLIANT_PAYMENT_OPTIONS, [
    "HOSTED_CARD_CHECKOUT",
    "BANK_ACCOUNT_REDIRECT",
  ]);
});

test("gate interpretation refuses enabled live-capture echoes", () => {
  const interpreted = policy.interpretGatewayStatus({
    liveMode: "LIVE",
    liveCaptureAllowed: true,
    sandboxIntentsAllowed: true,
    panCvvAccepted: true,
    compliantPaymentOptions: ["HOSTED_CARD_CHECKOUT"],
  });
  assert.equal(interpreted.liveMode, "DISABLED");
  assert.equal(interpreted.liveCaptureAllowed, false);
  assert.equal(interpreted.panCvvAccepted, false);
  assert.equal(interpreted.sandboxIntentsAllowed, true);
  assert.match(interpreted.detail, /DISABLED/i);
});
