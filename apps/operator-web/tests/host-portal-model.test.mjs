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

const { buildHostPortalModel } = loadModule("lib/host-portal-model.ts");

test("empty sites keep finance disabled", () => {
  const model = buildHostPortalModel({
    state: "live",
    status: {
      pilotMode: "READ_ONLY_OPERATIONS",
      financeViewMode: "DISABLED",
      uptimeClaimAllowed: false,
      financeViewsEnabled: false,
    },
    sites: [],
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.gate.financeViewsEnabled, false);
  assert.equal(model.financeViewsHonest, false);
});

test("live sites ignore finance and uptime enablement echoes", () => {
  const model = buildHostPortalModel({
    state: "live",
    status: {
      pilotMode: "READ_ONLY_OPERATIONS",
      financeViewMode: "ENABLED",
      uptimeClaimAllowed: true,
      financeViewsEnabled: true,
    },
    sites: [
      {
        organizationId: "org",
        siteId: "site-1",
        siteName: "Depot A",
        stationCount: 4,
        onlineStationCount: 2,
        freshness: "FRESH",
        observedAt: "2026-12-02T00:00:00Z",
        note: null,
        uptimeClaimAllowed: true,
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.siteCount, 1);
  assert.equal(model.gate.financeViewMode, "DISABLED");
  assert.equal(model.items[0].uptimeClaimAllowedHonest, false);
  assert.equal(model.items[0].uptimeClaimAllowedClaim, true);
});
