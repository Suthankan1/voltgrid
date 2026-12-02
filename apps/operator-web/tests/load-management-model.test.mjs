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
  const localRequire = (id) => {
    if (id === "@/lib/auth" || id.endsWith("/auth") || id === "./auth") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))),
      );
    }
    return require(id);
  };
  vm.runInThisContext(
    `(function(exports, require, module) {\n${outputText}\n})`,
  )(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/load-management-policy.ts");
const { parseLoadManagementStatus, parseSiteImportLimit } = loadModule(
  "lib/load-management-api.ts",
);
const { buildLoadManagementModel } = loadModule("lib/load-management-model.ts");

test("dynamic load control stays disabled", () => {
  assert.equal(policy.DYNAMIC_LOAD_CONTROL_MODE, "DISABLED");
  assert.equal(policy.mayDispatchDynamicProfile(), false);
  assert.equal(policy.remainingAmps(100, 80), 20);
});

test("interpretLoadManagementStatus stays fail-closed", () => {
  const suspicious = policy.interpretLoadManagementStatus({
    dynamicControlMode: "ENABLED",
    dynamicRemoteDispatchAllowed: true,
    staticAllocationAllowed: true,
  });
  assert.equal(suspicious.dynamicRemoteDispatchAllowed, false);
  assert.equal(suspicious.dynamicControlMode, "DISABLED");
  assert.equal(suspicious.staticAllocationAllowed, true);
});

test("parsers and model withhold dynamic dispatch", () => {
  assert.equal(parseLoadManagementStatus(null), null);
  assert.ok(
    parseSiteImportLimit({
      id: "sil_1",
      organizationId: "org_a",
      siteId: "site-1",
      version: 1,
      limitAmps: 100,
      phaseCount: 3,
      source: "ELECTRICAL_SURVEY",
      approvedBy: "ops",
      effectiveFrom: "2026-01-01T00:00:00Z",
      effectiveTo: null,
      status: "ACTIVE",
      createdAt: "2026-01-01T00:00:00Z",
    }),
  );
  const live = buildLoadManagementModel({
    state: "live",
    status: {
      dynamicControlMode: "DISABLED",
      dynamicRemoteDispatchAllowed: false,
      staticAllocationAllowed: true,
    },
    siteId: "site-1",
    importLimit: {
      id: "sil_1",
      organizationId: "org_a",
      siteId: "site-1",
      version: 1,
      limitAmps: 100,
      phaseCount: 3,
      source: "ELECTRICAL_SURVEY",
      approvedBy: "ops",
      effectiveFrom: "2026-01-01T00:00:00Z",
      effectiveTo: null,
      status: "ACTIVE",
      createdAt: "2026-01-01T00:00:00Z",
    },
    allocations: [
      {
        id: "alloc_1",
        organizationId: "org_a",
        siteId: "site-1",
        importLimitId: "sil_1",
        stationId: "CP-1",
        evseId: 1,
        allocatedAmps: 32,
        createdAt: "2026-01-02T00:00:00Z",
      },
    ],
    remainingAmps: 68,
  });
  assert.equal(live.availability, "live");
  assert.equal(live.gate.dynamicRemoteDispatchAllowed, false);
  assert.equal(live.remainingAmps, 68);
  assert.equal(live.allocations[0].allocatedAmps, 32);
});
