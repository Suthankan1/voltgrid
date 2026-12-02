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
      const target = path.resolve(path.dirname(absPath), id);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const journey = loadModule("lib/driver-journey-composition.ts");

const FAIL_CLOSED_STEPS = [
  "shell",
  "connectivity",
  "discover",
  "charger",
  "command",
  "session",
  "history",
  "payment",
];

test("composed driver journey keeps shell→payment fail-closed over landed surfaces", () => {
  const steps = journey.composeDriverJourney({
    shellStatus: {
      liveRemoteStartStop: false,
      licensedPaymentCapture: false,
      licensedMapTiles: false,
      offlineSensitiveFinancialCache: false,
      nativeTranslationReviewComplete: false,
      chargerOfflineAuthorization: false,
      universalOfflineStart: false,
      shellRoutesDocumented: true,
    },
    discoveryPage: {
      mapProviderMode: "DISABLED",
      content: [
        { siteId: "site-1", name: "Colombo Harbor", availability: "AVAILABLE" },
        { siteId: "site-2", name: "Kandy Depot", availability: "STALE" },
      ],
    },
    commandDecision: {
      disposition: "ACCEPTED_FOR_DISPATCH",
      dispatchMode: "LIVE",
      action: "RequestStartTransaction",
      dispatched: true,
      stationId: "CP-1",
      evseId: 1,
    },
    liveSession: {
      transportMode: "POLL_ONLY",
      paymentDisplayMode: "DISABLED",
      measurementFreshness: "FRESH",
      deliveredEnergyStatus: "OBSERVED",
      estimateStatus: "NONE",
    },
    historyPage: {
      exportMode: "DISABLED",
      content: [
        {
          receipt: {
            missingReceipt: false,
            paymentStatus: "SETTLED",
            paidInvoiceClaim: true,
          },
        },
      ],
    },
  });

  assert.deepEqual(
    steps.map((step) => step.step),
    FAIL_CLOSED_STEPS,
  );
  assert.ok(steps.every((step) => step.allowed));
  assert.doesNotThrow(() => journey.assertDriverJourneyFailClosed(steps));

  const command = steps.find((step) => step.step === "command");
  assert.equal(command.detail, "charging.liveHardwareDisabled");

  const connectivity = steps.find((step) => step.step === "connectivity");
  assert.match(connectivity.detail, /charger offline capability DISABLED/);
});

test("missing payloads still keep journey gates closed", () => {
  const steps = journey.composeDriverJourney({});
  assert.deepEqual(
    steps.map((step) => step.step),
    FAIL_CLOSED_STEPS,
  );
  assert.ok(steps.every((step) => step.allowed));
  assert.doesNotThrow(() => journey.assertDriverJourneyFailClosed(steps));
});

test("app or station offline keeps connectivity step fail-closed", () => {
  for (const connectivity of [
    { appOnline: false, stationReachable: true },
    { appOnline: true, stationReachable: false },
    { appOnline: false, stationReachable: false },
  ]) {
    const steps = journey.composeDriverJourney({ connectivity });
    const step = steps.find((row) => row.step === "connectivity");
    assert.equal(step.allowed, true);
    assert.match(step.detail, /offline denies live remote commands/);
    assert.doesNotThrow(() => journey.assertDriverJourneyFailClosed(steps));
  }
});
