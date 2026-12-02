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
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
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

const policy = loadModule("lib/vehicle-profile-policy.ts");
const chrome = loadModule("lib/vehicle-profile-chrome.ts");

test("catalogue interpretation fail-closes verified and claim flags", () => {
  const interpreted = policy.interpretVehicleCatalogueStatus({
    catalogueMode: "UNVERIFIED_ONLY",
    verifiedCataloguePromotionEnabled: true,
    chargeCurveClaimAllowed: true,
    arrivalRangeClaimAllowed: true,
  });
  assert.equal(interpreted.catalogueMode, "UNVERIFIED_ONLY");
  assert.equal(interpreted.verifiedCatalogueAllowed, false);
  assert.equal(interpreted.chargeCurveClaimAllowed, false);
  assert.equal(interpreted.arrivalRangeClaimAllowed, false);
});

test("vehicle list interpretation never invents a default", () => {
  const empty = policy.interpretDriverVehicles([]);
  assert.equal(empty.vehicleCount, 0);
  assert.equal(empty.defaultVehicleId, null);

  const live = policy.interpretDriverVehicles([
    {
      id: "v1",
      organizationId: "org",
      driverSubjectId: "drv",
      displayName: "Leaf",
      connectorStandard: "CCS2",
      powerType: "DC",
      catalogueEntryId: null,
      attributeSource: "USER_DECLARED",
      isDefault: true,
      status: "ACTIVE",
    },
    {
      id: "v2",
      organizationId: "org",
      driverSubjectId: "drv",
      displayName: "Deleted",
      connectorStandard: null,
      powerType: null,
      catalogueEntryId: null,
      attributeSource: "USER_DECLARED",
      isDefault: false,
      status: "DELETED",
    },
  ]);
  assert.equal(live.vehicleCount, 1);
  assert.equal(live.defaultVehicleId, "v1");
});

test("chrome model keeps claim gates off for live and empty snapshots", () => {
  const empty = chrome.buildVehicleProfileChromeModel({
    state: "live",
    vehicles: [],
    catalogue: {
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    },
    interpretation: policy.interpretDriverVehicles([]),
    catalogueInterpretation: policy.interpretVehicleCatalogueStatus({
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    }),
  });
  assert.equal(empty.availability, "empty");
  assert.equal(empty.verifiedCatalogueAllowed, false);
  assert.equal(empty.chargeCurveClaimAllowed, false);

  const live = chrome.buildVehicleProfileChromeModel({
    state: "live",
    vehicles: [
      {
        id: "v1",
        organizationId: "org",
        driverSubjectId: "drv",
        displayName: "Leaf",
        connectorStandard: "CCS2",
        powerType: "DC",
        catalogueEntryId: null,
        attributeSource: "USER_DECLARED",
        isDefault: true,
        status: "ACTIVE",
      },
    ],
    catalogue: {
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    },
    interpretation: policy.interpretDriverVehicles([
      {
        id: "v1",
        organizationId: "org",
        driverSubjectId: "drv",
        displayName: "Leaf",
        connectorStandard: "CCS2",
        powerType: "DC",
        catalogueEntryId: null,
        attributeSource: "USER_DECLARED",
        isDefault: true,
        status: "ACTIVE",
      },
    ]),
    catalogueInterpretation: policy.interpretVehicleCatalogueStatus({
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    }),
  });
  assert.equal(live.availability, "live");
  assert.equal(live.items.length, 1);
  assert.equal(live.items[0].displayName, "Leaf");
  assert.equal(live.arrivalRangeClaimAllowed, false);
});

test("unavailable snapshot surfaces message without inventing vehicles", () => {
  const model = chrome.buildVehicleProfileChromeModel({
    state: "unavailable",
    message: "Station API is not configured.",
    interpretation: policy.interpretDriverVehicles(null),
    catalogueInterpretation: policy.interpretVehicleCatalogueStatus(null),
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.items.length, 0);
  assert.match(model.message, /not configured/i);
});
