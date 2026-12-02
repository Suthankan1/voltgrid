import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { afterEach, test } from "node:test";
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
      const target = path.resolve(path.dirname(absPath), cleaned);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const api = loadModule("lib/driver-vehicle-api.ts");

const originalFetch = globalThis.fetch;
const originalUrl = process.env.STATION_GRAPHQL_URL;
const originalOrg = process.env.DRIVER_ORGANIZATION_ID;

afterEach(() => {
  globalThis.fetch = originalFetch;
  if (originalUrl === undefined) delete process.env.STATION_GRAPHQL_URL;
  else process.env.STATION_GRAPHQL_URL = originalUrl;
  if (originalOrg === undefined) delete process.env.DRIVER_ORGANIZATION_ID;
  else process.env.DRIVER_ORGANIZATION_ID = originalOrg;
});

test("missing organization is unconfigured", async () => {
  delete process.env.DRIVER_ORGANIZATION_ID;
  const snapshot = await api.getDriverVehicles({});
  assert.equal(snapshot.state, "unconfigured");
  assert.equal(snapshot.mayClaimChargeCurveOrRange, false);
});

test("refuses suspicious verified catalogue enablement", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  globalThis.fetch = async () =>
    Response.json({
      data: {
        vehicleCatalogueStatus: {
          catalogueMode: "VERIFIED",
          verifiedCataloguePromotionEnabled: true,
          chargeCurveClaimAllowed: true,
          arrivalRangeClaimAllowed: true,
        },
        driverVehicles: [],
      },
    });
  const snapshot = await api.getDriverVehicles({ organizationId: "org-1" });
  assert.equal(snapshot.state, "unavailable");
  assert.match(snapshot.message, /UNVERIFIED_ONLY/i);
});

test("fetches driverVehicles under UNVERIFIED_ONLY catalogue", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  globalThis.fetch = async (_url, options) => {
    const body = JSON.parse(options.body);
    assert.match(body.query, /driverVehicles/);
    assert.match(body.query, /vehicleCatalogueStatus/);
    assert.deepEqual(body.variables, { organizationId: "org-1" });
    return Response.json({
      data: {
        vehicleCatalogueStatus: {
          catalogueMode: "UNVERIFIED_ONLY",
          verifiedCataloguePromotionEnabled: false,
          chargeCurveClaimAllowed: false,
          arrivalRangeClaimAllowed: false,
        },
        driverVehicles: [
          {
            id: "veh-1",
            organizationId: "org-1",
            driverSubjectId: "driver-1",
            displayName: "Leaf",
            connectorStandard: "CCS2",
            powerType: "DC",
            catalogueEntryId: null,
            attributeSource: "USER_DECLARED",
            isDefault: true,
            status: "ACTIVE",
            createdAt: "2026-12-02T07:00:00Z",
            updatedAt: "2026-12-02T07:00:00Z",
          },
        ],
      },
    });
  };

  const snapshot = await api.getDriverVehicles({ organizationId: "org-1" });
  assert.equal(snapshot.state, "live");
  assert.equal(snapshot.catalogue.catalogueMode, "UNVERIFIED_ONLY");
  assert.equal(snapshot.vehicles[0].displayName, "Leaf");
  assert.equal(snapshot.mayUseVerifiedCatalogue, false);
  assert.equal(snapshot.mayClaimChargeCurveOrRange, false);
});

test("driver errors withhold upstream diagnostics", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  for (const failure of [
    async () => Response.json({ errors: [{ message: "internal-diagnostic-marker" }] }),
    async () => { throw new Error("internal-diagnostic-marker"); },
  ]) {
    globalThis.fetch = failure;
    const result = await api.getDriverVehicles({ organizationId: "org" });
    assert.equal(result.state, "unavailable");
    assert.doesNotMatch(result.message, /internal-diagnostic-marker/);
  }
});
