import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);
const cache = new Map();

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
    if (id === "./auth" || id === "./auth.ts") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      if (target.endsWith(".mjs")) return require(target);
      return loadTs(path.relative(libDir, `${target}.ts`));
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

const policy = loadTs("settlement-export-policy.ts");
const { parseSettlementExportStatus } = loadTs("settlement-export-api.ts");
const { buildSettlementExportModel } = loadTs("settlement-export-model.ts");

test("roaming export stays disabled and revenue is never invented", () => {
  assert.equal(policy.ROAMING_EXPORT_MODE, "DISABLED");
  assert.equal(policy.mayExportRoamingPartnerSettlement(), false);
  assert.equal(policy.mayInventMissingRevenue(), false);
});

test("interpretSettlementExportStatus stays fail-closed", () => {
  const suspicious = policy.interpretSettlementExportStatus({
    roamingExportMode: "ENABLED",
    roamingExportEnabled: true,
    maxExportRows: 500,
  });
  assert.equal(suspicious.roamingExportEnabled, false);
  assert.equal(suspicious.roamingModeLabel, "DISABLED");
  assert.equal(suspicious.maxExportRows, 500);
});

test("csvSafeCell prefixes formula-like values", () => {
  assert.equal(policy.csvSafeCell("=1+1"), "'=1+1");
  assert.equal(policy.csvSafeCell("plain"), "plain");
});

test("parsers and model keep roaming off", () => {
  assert.equal(parseSettlementExportStatus(null), null);
  assert.ok(
    parseSettlementExportStatus({
      roamingExportMode: "DISABLED",
      roamingExportEnabled: false,
      maxExportRows: 1000,
    }),
  );
  const live = buildSettlementExportModel({
    state: "live",
    status: {
      roamingExportMode: "ENABLED",
      roamingExportEnabled: true,
      maxExportRows: 250,
    },
  });
  assert.equal(live.availability, "live");
  assert.equal(live.roamingExportEnabled, false);
  assert.deepEqual(live.scopes, ["CPO", "HOST"]);
  assert.equal(
    buildSettlementExportModel({ state: "unavailable", message: "down" }).availability,
    "unavailable",
  );
});
