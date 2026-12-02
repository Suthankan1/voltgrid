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

const { buildCorporateAllowanceModel } = loadModule("lib/corporate-allowance-model.ts");

test("needs-fleet when status loads without fleetId", () => {
  const model = buildCorporateAllowanceModel({
    state: "live",
    status: { settlementMode: "DISABLED", settlementEnabled: false },
    rules: [],
    fleetId: null,
  });
  assert.equal(model.availability, "needs-fleet");
  assert.equal(model.gate.settlementEnabled, false);
});

test("live rules keep settlement disabled", () => {
  const model = buildCorporateAllowanceModel({
    state: "live",
    status: { settlementMode: "ENABLED", settlementEnabled: true },
    fleetId: "flt-1",
    rules: [
      {
        id: "rule-1",
        organizationId: "org",
        fleetId: "flt-1",
        version: 1,
        currency: "LKR",
        periodTimezone: "Asia/Colombo",
        periodStart: "2026-12-01",
        periodEnd: "2026-12-31",
        budgetMinor: 100000,
        scopeType: "FLEET",
        scopeId: null,
        status: "ACTIVE",
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.ruleCount, 1);
  assert.equal(model.gate.settlementMode, "DISABLED");
  assert.equal(model.gate.settlementEnabled, false);
  assert.equal(model.items[0].budgetLabel.includes("100000"), true);
});
