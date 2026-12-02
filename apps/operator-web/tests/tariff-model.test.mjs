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

const { buildTariffModel } = loadModule("lib/tariff-model.ts");

test("empty versions keep payment capture disabled", () => {
  const model = buildTariffModel({ state: "live", versions: [] });
  assert.equal(model.availability, "empty");
  assert.equal(model.gate.paymentCaptureEnabled, false);
  assert.equal(model.versionCount, 0);
});

test("live versions keep payment capture disabled", () => {
  const model = buildTariffModel({
    state: "live",
    versions: [
      {
        id: "tv-1",
        organizationId: "org",
        siteId: null,
        stationId: null,
        evseId: null,
        scope: "ORGANIZATION",
        version: 1,
        currency: "LKR",
        timezone: "Asia/Colombo",
        roundingPolicy: "HALF_UP_SCALE_2",
        effectiveFrom: "2026-12-01T00:00:00Z",
        effectiveTo: null,
        status: "PUBLISHED",
        components: [{ type: "ENERGY", unitPriceLkr: 50, taxBps: null }],
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.versionCount, 1);
  assert.equal(model.gate.paymentCaptureMode, "DISABLED");
  assert.equal(model.items[0].componentCount, 1);
});

test("unavailable snapshot preserves message", () => {
  const model = buildTariffModel({
    state: "unavailable",
    message: "Station API is not configured.",
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.errorMessage, "Station API is not configured.");
  assert.equal(model.gate.paymentCaptureEnabled, false);
});
