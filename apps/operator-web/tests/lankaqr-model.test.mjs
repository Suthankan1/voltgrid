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

const { buildLankaQrModel } = loadModule("lib/lankaqr-model.ts");

test("live status keeps capture disabled", () => {
  const model = buildLankaQrModel({
    state: "live",
    status: {
      captureMode: "DISABLED",
      liveCaptureAllowed: false,
      sandboxIntentsAllowed: true,
    },
  });
  assert.equal(model.availability, "live");
  assert.equal(model.gate.liveCaptureAllowed, false);
  assert.equal(model.liveCaptureHonest, false);
});

test("enabled GraphQL echoes still fail closed", () => {
  const model = buildLankaQrModel({
    state: "live",
    status: {
      captureMode: "ENABLED",
      liveCaptureAllowed: true,
      sandboxIntentsAllowed: true,
    },
  });
  assert.equal(model.gate.captureMode, "DISABLED");
  assert.equal(model.gate.liveCaptureAllowed, false);
  assert.equal(model.liveCaptureHonest, false);
});

test("unavailable snapshot preserves message", () => {
  const model = buildLankaQrModel({
    state: "unavailable",
    message: "Station API is not configured.",
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.errorMessage, "Station API is not configured.");
  assert.equal(model.gate.liveCaptureAllowed, false);
});
