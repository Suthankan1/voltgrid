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

const policy = loadModule("lib/lankaqr-policy.ts");

test("lankaqr capture stays disabled", () => {
  assert.equal(policy.LANKAQR_CAPTURE_MODE, "DISABLED");
  assert.equal(policy.mayCallLiveAcquirer(), false);
  assert.equal(policy.mayCaptureLiveQrPayment(), false);
});

test("gate interpretation refuses enabled live-capture echoes", () => {
  const interpreted = policy.interpretLankaQrStatus({
    captureMode: "ENABLED",
    liveCaptureAllowed: true,
    sandboxIntentsAllowed: true,
  });
  assert.equal(interpreted.captureMode, "DISABLED");
  assert.equal(interpreted.liveCaptureAllowed, false);
  assert.equal(interpreted.sandboxIntentsAllowed, true);
  assert.match(interpreted.detail, /DISABLED/i);
});
