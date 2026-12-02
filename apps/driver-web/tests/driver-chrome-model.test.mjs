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
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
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

const chrome = loadTs("driver-chrome-model.ts");
const { DISABLED_DRIVER_SHELL_STATUS } = loadTs("driver-shell-status-policy.ts");

test("primary chrome nav covers discover through support", () => {
  const nav = chrome.driverPrimaryChromeNav();
  const ids = nav.map((item) => item.id);
  assert.deepEqual(ids, ["discover", "qr", "session", "history", "support"]);
  assert.equal(nav[0].href, "/discover");
});

test("discover and session chrome keep live gates off", () => {
  const shell = {
    state: "live",
    status: { ...DISABLED_DRIVER_SHELL_STATUS },
    detail: "all live capabilities DISABLED",
  };
  const discover = chrome.buildDiscoverChromeModel(shell);
  assert.equal(discover.mapTilesAllowed, false);
  assert.equal(discover.liveRemoteAllowed, false);
  assert.equal(discover.availability, "unavailable");

  const session = chrome.buildSessionChromeModel(shell);
  assert.equal(session.liveActionsAllowed, false);
  assert.equal(session.paymentSuccessAllowed, false);
  assert.equal(session.acceptedImpliesCharging, false);
  assert.equal(session.availability, "unconfigured");
});

test("session chrome polls live projection without payment or charging invent", () => {
  const shell = {
    state: "live",
    status: { ...DISABLED_DRIVER_SHELL_STATUS },
    detail: "all live capabilities DISABLED",
  };
  const model = chrome.buildSessionChromeModel(shell, {
    state: "live",
    statusLabel: "session.status.observed",
    interpretation: {
      mayPoll: true,
      mayShowPaymentSuccess: false,
      mayClaimDefinitiveMeasurement: true,
      mayShowSettledCost: false,
      detail: "payment display DISABLED; poll-only projection",
    },
    session: {
      stationId: "STA-1",
      transactionId: "txn-1",
      evseId: 1,
      lifecycleStatus: "ACTIVE",
      startedAt: "2026-12-02T07:00:00Z",
      endedAt: null,
      elapsedSeconds: 60,
      deliveredEnergyStatus: "KNOWN",
      deliveredEnergyKwh: 1.5,
      latestPowerKw: 6,
      socPercent: null,
      lastSampledAt: "2026-12-02T07:01:00Z",
      measurementFreshness: "FRESH",
      estimateStatus: "UNAVAILABLE",
      estimatedCostLkr: 999,
      transportMode: "POLL_ONLY",
      paymentDisplayMode: "DISABLED",
      unknownFields: [],
      detail: null,
    },
  });
  assert.equal(model.availability, "live");
  assert.equal(model.liveActionsAllowed, false);
  assert.equal(model.paymentSuccessAllowed, false);
  assert.equal(model.acceptedImpliesCharging, false);
  assert.equal(model.observedImpliesPayment, false);
  assert.match(model.session.estimatedCostLabel, /withheld|DISABLED/i);
  assert.equal(model.session.deliveredEnergyKwh, 1.5);
  assert.equal(model.session.mayPoll, true);
});

test("discover chrome lists sites without enabling map tiles or inventing free capacity", () => {
  const shell = {
    state: "live",
    status: { ...DISABLED_DRIVER_SHELL_STATUS },
    detail: "all live capabilities DISABLED",
  };
  const live = chrome.buildDiscoverChromeModel(shell, {
    state: "live",
    page: 0,
    size: 20,
    totalElements: 2,
    totalPages: 1,
    hasNext: false,
    mapProviderMode: "DISABLED",
    viewport: { southLat: 6.8, westLng: 79.7, northLat: 7.0, eastLng: 80.0 },
    sites: [],
    interpretation: {
      sites: [
        {
          siteId: "site-1",
          name: "Colombo Hub",
          latitude: 6.9,
          longitude: 79.85,
          availability: "AVAILABLE",
          accessibilityStatus: "UNKNOWN",
          connectors: [{ stationId: "CP-1", evseId: 1, connectorId: 1, status: "AVAILABLE" }],
        },
        {
          siteId: "site-2",
          name: "Stale Depot",
          latitude: 6.91,
          longitude: 79.86,
          availability: "STALE",
          accessibilityStatus: "UNKNOWN",
          connectors: [],
        },
      ],
      mayShowMapTiles: false,
      definitiveFreeCount: 1,
      detail: "discovery list interpreted fail-closed",
    },
  });
  assert.equal(live.availability, "live");
  assert.equal(live.mapTilesAllowed, false);
  assert.equal(live.definitiveFreeCount, 1);
  assert.equal(live.items[0].definitiveFree, true);
  assert.equal(live.items[1].definitiveFree, false);

  const suspicious = chrome.buildDiscoverChromeModel(shell, {
    state: "live",
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    hasNext: false,
    mapProviderMode: "ENABLED",
    viewport: { southLat: 6.8, westLng: 79.7, northLat: 7.0, eastLng: 80.0 },
    sites: [],
    interpretation: {
      sites: [
        {
          siteId: "site-1",
          name: "Colombo Hub",
          availability: "AVAILABLE",
          connectors: [],
        },
      ],
      mayShowMapTiles: false,
      definitiveFreeCount: 0,
      detail: "map provider claimed enabled while product gate stays DISABLED",
    },
  });
  assert.equal(suspicious.mapTilesAllowed, false);
  assert.equal(suspicious.definitiveFreeCount, 0);
});

test("history chrome withholds export and invents no paid invoice claims", () => {
  const unavailable = chrome.buildHistoryChromeModel({
    state: "unavailable",
    message: "Station API is not configured.",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "history page missing" },
  });
  assert.equal(unavailable.availability, "unavailable");
  assert.equal(unavailable.exportAllowed, false);

  const live = chrome.buildHistoryChromeModel({
    state: "live",
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    hasNext: false,
    exportMode: "DISABLED",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "export DISABLED" },
    items: [
      {
        organizationId: "org",
        stationId: "CP-1",
        transactionId: "TX-1",
        evseId: 1,
        lifecycleStatus: "ENDED",
        completenessStatus: "COMPLETE",
        startedAt: "2026-12-02T06:00:00Z",
        endedAt: "2026-12-02T07:00:00Z",
        linkedAt: "2026-12-02T07:01:00Z",
        receipt: {
          missingReceipt: false,
          receiptId: "rcpt-1",
          receiptNumber: "R-1",
          lifecycleStatus: "FINAL",
          paymentStatus: "SETTLED",
          totalLkr: 1200,
          paidInvoiceClaim: true,
        },
        supportReference: "R-1",
        exportAllowed: true,
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.exportAllowed, false);
  assert.match(live.items[0].paymentLabel, /withheld|DISABLED/i);
  assert.equal(live.items[0].canDownloadReceipt, false);
  assert.match(live.items[0].downloadWithholdReason, /Paid-invoice claim/i);
});

test("history chrome allows estimate receipt download when claim stays false", () => {
  const live = chrome.buildHistoryChromeModel({
    state: "live",
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    hasNext: false,
    exportMode: "DISABLED",
    interpretation: { mayExport: false, mayClaimAnyPaidInvoice: false, detail: "export DISABLED" },
    items: [
      {
        organizationId: "org",
        stationId: "CP-2",
        transactionId: "TX-2",
        evseId: 1,
        lifecycleStatus: "ENDED",
        completenessStatus: "COMPLETE",
        startedAt: "2026-12-02T06:00:00Z",
        endedAt: "2026-12-02T07:00:00Z",
        linkedAt: "2026-12-02T07:01:00Z",
        receipt: {
          missingReceipt: false,
          receiptId: "rcpt-2",
          receiptNumber: "VG-R-2",
          lifecycleStatus: "ISSUED",
          paymentStatus: "UNSETTLED",
          totalLkr: 250,
          paidInvoiceClaim: false,
        },
        supportReference: "VG-R-2",
        exportAllowed: false,
      },
    ],
  });
  assert.equal(live.items[0].canDownloadReceipt, true);
  assert.equal(live.items[0].receiptId, "rcpt-2");
  assert.equal(live.items[0].downloadWithholdReason, null);
});

test("payment chrome stays capture-disabled", () => {
  const payment = chrome.buildPaymentChromeModel();
  assert.equal(payment.captureEnabled, false);
});

test("vehicles chrome keeps catalogue UNVERIFIED_ONLY without curve/range claims", () => {
  const empty = chrome.buildVehiclesChromeModel({
    state: "live",
    catalogue: {
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    },
    vehicles: [],
    mayUseVerifiedCatalogue: false,
    mayClaimChargeCurveOrRange: false,
  });
  assert.equal(empty.availability, "empty");
  assert.equal(empty.verifiedCatalogueAllowed, false);
  assert.equal(empty.chargeCurveClaimAllowed, false);
  assert.equal(empty.arrivalRangeClaimAllowed, false);

  const live = chrome.buildVehiclesChromeModel({
    state: "live",
    catalogue: {
      catalogueMode: "UNVERIFIED_ONLY",
      verifiedCataloguePromotionEnabled: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
    },
    vehicles: [
      {
        id: "veh-1",
        organizationId: "org",
        driverSubjectId: "drv",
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
    mayUseVerifiedCatalogue: false,
    mayClaimChargeCurveOrRange: false,
  });
  assert.equal(live.availability, "live");
  assert.equal(live.catalogueMode, "UNVERIFIED_ONLY");
  assert.equal(live.items[0].displayName, "Leaf");
  assert.equal(live.chargeCurveClaimAllowed, false);
});

test("an unexpected map mode withholds free claims on each discovery row", () => {
  const page = { mapProviderMode: "LIVE", content: [{ siteId: "1", name: "Depot", availability: "AVAILABLE" }] };
  const interpretation = loadTs("discovery-list-policy.ts").interpretDiscoveredSitePage(page);
  const model = chrome.buildDiscoverChromeModel({ detail: "" }, { state: "live", ...page, interpretation });
  assert.equal(model.definitiveFreeCount, 0);
  assert.equal(model.items[0].definitiveFree, false);
  assert.equal(model.items[0].availability, "UNKNOWN");
});
