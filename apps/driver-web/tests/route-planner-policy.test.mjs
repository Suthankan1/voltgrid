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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/route-planner-policy.ts");

test("licensed routing stays disabled and guarantees stay false", () => {
  assert.equal(policy.LICENSED_ROUTING_PROVIDER_MODE, "DISABLED");
  assert.equal(policy.mayCallLiveRoutingProvider(), false);
  assert.equal(policy.mayClaimGuaranteedArrivalSoc(), false);
  assert.equal(policy.mayClaimGuaranteedChargerAvailability(), false);
});

test("gate interpretation refuses live provider and guarantee claims", () => {
  const interpreted = policy.interpretRoutePlannerStatus({
    licensedRoutingProviderMode: "ENABLED",
    liveProviderAllowed: true,
    syntheticPlansAllowed: true,
    arrivalSocGuaranteed: true,
    chargerAvailabilityGuaranteed: true,
  });
  assert.equal(interpreted.providerMode, "DISABLED");
  assert.equal(interpreted.liveProviderAllowed, false);
  assert.equal(interpreted.arrivalSocGuaranteed, false);
  assert.equal(interpreted.chargerAvailabilityGuaranteed, false);
});

test("plan interpretation never claims SoC or charger availability", () => {
  const interpreted = policy.interpretRoutePlan({
    id: "p1",
    organizationId: "org",
    driverSubjectId: "drv",
    originLat: "1",
    originLon: "2",
    destLat: "3",
    destLon: "4",
    vehicleId: null,
    connectorType: null,
    locationConsent: true,
    status: "PLANNED_SYNTHETIC",
    uncertaintyNote: "GUARANTEED arrival",
    stops: [],
    arrivalSocGuaranteed: true,
    chargerAvailabilityGuaranteed: true,
    createdAt: "2026-12-02T00:00:00Z",
  });
  assert.equal(interpreted.arrivalSocClaim, false);
  assert.equal(interpreted.chargerAvailabilityClaim, false);
  assert.equal(interpreted.liveProviderClaim, false);
  assert.match(interpreted.detail, /fail-closed/i);
});

test("status and plan requests use schema-valid plan ID variables", async (t) => {
  const api = loadModule("lib/route-planner-api.ts");
  const previous = process.env.STATION_GRAPHQL_URL;
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  t.after(() => {
    if (previous === undefined) delete process.env.STATION_GRAPHQL_URL;
    else process.env.STATION_GRAPHQL_URL = previous;
  });
  const requests = [];
  t.mock.method(globalThis, "fetch", async (_, init) => {
    requests.push(JSON.parse(init.body));
    return Response.json({ data: {} });
  });
  await api.getDriverRoutePlanner({ organizationId: "org" });
  await api.getDriverRoutePlanner({ organizationId: "org", planId: "p1" });
  assert.doesNotMatch(requests[0].query, /\$planId|routePlan\(/);
  assert.match(requests[1].query, /\$planId: ID!/);
  assert.deepEqual(requests[1].variables, { organizationId: "org", planId: "p1" });
});

test("planner withholds an itinerary that does not match the requested plan", async (t) => {
  const api = loadModule("lib/route-planner-api.ts");
  const previous = process.env.STATION_GRAPHQL_URL;
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  t.after(() => {
    if (previous === undefined) delete process.env.STATION_GRAPHQL_URL;
    else process.env.STATION_GRAPHQL_URL = previous;
  });
  const gate = { licensedRoutingProviderMode: "DISABLED", liveProviderAllowed: false,
    syntheticPlansAllowed: true, arrivalSocGuaranteed: false, chargerAvailabilityGuaranteed: false };
  const plan = { id: "other", organizationId: "org", driverSubjectId: "driver", originLat: "1", originLon: "2",
    destLat: "3", destLon: "4", locationConsent: true, status: "PLANNED", uncertaintyNote: "Synthetic",
    arrivalSocGuaranteed: false, chargerAvailabilityGuaranteed: false, createdAt: "t", stops: [],
    vehicleId: null, connectorType: null };
  t.mock.method(globalThis, "fetch", async () => Response.json({ data: { routePlannerStatus: gate, routePlan: plan } }));
  assert.equal((await api.getDriverRoutePlanner({ organizationId: "org", planId: "expected" })).state, "unavailable");
  assert.equal((await api.getDriverRoutePlanner({ organizationId: "org", planId: "other" })).state, "live");
});
