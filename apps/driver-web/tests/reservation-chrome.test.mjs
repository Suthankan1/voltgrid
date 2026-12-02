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

const policy = loadModule("lib/reservation-profile-policy.ts");
const chrome = loadModule("lib/reservation-chrome.ts");

test("gate interpretation fail-closes charger and payment claims", () => {
  const interpreted = policy.interpretReservationGateStatus({
    chargerConfirmedMode: "ENABLED",
    chargerConfirmedEnabled: true,
    paymentCaptureEnabled: true,
    defaultFeeDisclosure: "Fees disclosed",
  });
  assert.equal(interpreted.chargerConfirmedMode, "DISABLED");
  assert.equal(interpreted.chargerConfirmedEnabled, false);
  assert.equal(interpreted.paymentCaptureEnabled, false);
});

test("reservation display never claims charger confirmation", () => {
  const flags = policy.reservationDisplayFlags({
    id: "r1",
    organizationId: "org",
    driverSubjectId: "drv",
    stationId: "st",
    evseId: 1,
    status: "CONFIRMED",
    windowStart: "a",
    windowEnd: "b",
    expiresAt: "c",
    feeDisclosure: "fee",
    cancellationReason: null,
    capabilityOk: true,
    chargerConfirmed: true,
  });
  assert.equal(flags.chargerConfirmedClaim, false);
  assert.equal(flags.paymentCaptureClaim, false);
});

test("chrome model keeps gates off for live list", () => {
  const model = chrome.buildReservationChromeModel({
    state: "live",
    reservations: [
      {
        id: "r1",
        organizationId: "org",
        driverSubjectId: "drv",
        stationId: "st-1",
        evseId: 2,
        status: "PENDING",
        windowStart: "2026-12-02T10:00:00Z",
        windowEnd: "2026-12-02T11:00:00Z",
        expiresAt: "2026-12-02T09:55:00Z",
        feeDisclosure: "Hold fee disclosed",
        cancellationReason: null,
        capabilityOk: true,
        chargerConfirmed: false,
      },
    ],
    gate: {
      chargerConfirmedMode: "DISABLED",
      chargerConfirmedEnabled: false,
      paymentCaptureEnabled: false,
      defaultFeeDisclosure: "Hold fee disclosed",
    },
    interpretation: policy.interpretDriverReservations([
      {
        id: "r1",
        organizationId: "org",
        driverSubjectId: "drv",
        stationId: "st-1",
        evseId: 2,
        status: "PENDING",
        windowStart: "2026-12-02T10:00:00Z",
        windowEnd: "2026-12-02T11:00:00Z",
        expiresAt: "2026-12-02T09:55:00Z",
        feeDisclosure: "Hold fee disclosed",
        cancellationReason: null,
        capabilityOk: true,
        chargerConfirmed: false,
      },
    ]),
    gateInterpretation: policy.interpretReservationGateStatus({
      chargerConfirmedMode: "DISABLED",
      chargerConfirmedEnabled: false,
      paymentCaptureEnabled: false,
      defaultFeeDisclosure: "Hold fee disclosed",
    }),
  });
  assert.equal(model.availability, "live");
  assert.equal(model.chargerConfirmedEnabled, false);
  assert.equal(model.paymentCaptureEnabled, false);
  assert.equal(model.items[0].chargerConfirmedClaim, false);
  assert.equal(model.items[0].status, "PENDING");
});

test("unavailable snapshot invents no reservations", () => {
  const model = chrome.buildReservationChromeModel({
    state: "unavailable",
    message: "Station API is not configured.",
    interpretation: policy.interpretDriverReservations(null),
    gateInterpretation: policy.interpretReservationGateStatus(null),
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.items.length, 0);
});
