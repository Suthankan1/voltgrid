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

const policy = loadModule("lib/accessibility-survey-profile-policy.ts");
const chrome = loadModule("lib/accessibility-survey-chrome.ts");

test("gate interpretation fail-closes inference and keeps UNKNOWN distinct", () => {
  const interpreted = policy.interpretAccessibilitySurveyGate({
    inferenceMode: "ENABLED",
    inferenceAllowed: true,
    surveyRecordingAllowed: true,
    unknownDistinctFromNo: false,
  });
  assert.equal(interpreted.inferenceMode, "DISABLED");
  assert.equal(interpreted.inferenceAllowed, false);
  assert.equal(interpreted.unknownDistinctFromNo, true);
  assert.equal(interpreted.surveyRecordingAllowed, true);
});

test("survey flags never treat UNKNOWN as no or claim inference", () => {
  const flags = policy.surveyDisplayFlags({
    id: "s1",
    organizationId: "org",
    siteId: "site-1",
    surveyAt: "t",
    source: "MANUAL",
    surveyedBy: "ops",
    wheelchairAccess: "UNKNOWN",
    accessibleParking: "UNKNOWN",
    connectorReach: "UNKNOWN",
    approachPath: "UNKNOWN",
    lighting: "UNKNOWN",
    assistanceAvailable: "UNKNOWN",
    notes: null,
    status: "ACTIVE",
    stale: false,
    createdAt: "t",
  });
  assert.equal(flags.unknownTreatedAsNo, false);
  assert.equal(flags.inferenceClaimed, false);
  assert.match(flags.wheelchairLabel, /UNKNOWN/);
});

test("chrome model empty keeps gates fail-closed", () => {
  const model = chrome.buildAccessibilitySurveyChromeModel({
    state: "live",
    gate: {
      inferenceMode: "DISABLED",
      inferenceAllowed: false,
      surveyRecordingAllowed: true,
      unknownDistinctFromNo: true,
    },
    surveys: [],
    includeStale: false,
    gateInterpretation: policy.interpretAccessibilitySurveyGate({
      inferenceMode: "DISABLED",
      inferenceAllowed: false,
      surveyRecordingAllowed: true,
      unknownDistinctFromNo: true,
    }),
    interpretation: policy.interpretVerifiedAccessibleSites([]),
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.inferenceAllowed, false);
  assert.equal(model.unknownDistinctFromNo, true);
  assert.equal(model.items.length, 0);
});

test("chrome model live lists verified sites without inference claims", () => {
  const survey = {
    id: "s1",
    organizationId: "org",
    siteId: "site-1",
    surveyAt: "2026-12-02T07:40:00Z",
    source: "MANUAL",
    surveyedBy: "ops",
    wheelchairAccess: "VERIFIED_YES",
    accessibleParking: "VERIFIED_YES",
    connectorReach: "VERIFIED_YES",
    approachPath: "VERIFIED_YES",
    lighting: "UNKNOWN",
    assistanceAvailable: "VERIFIED_NO",
    notes: null,
    status: "ACTIVE",
    stale: false,
    createdAt: "2026-12-02T07:40:00Z",
  };
  const model = chrome.buildAccessibilitySurveyChromeModel({
    state: "live",
    gate: {
      inferenceMode: "DISABLED",
      inferenceAllowed: false,
      surveyRecordingAllowed: true,
      unknownDistinctFromNo: true,
    },
    surveys: [survey],
    includeStale: false,
    gateInterpretation: policy.interpretAccessibilitySurveyGate({
      inferenceMode: "DISABLED",
      inferenceAllowed: false,
      surveyRecordingAllowed: true,
      unknownDistinctFromNo: true,
    }),
    interpretation: policy.interpretVerifiedAccessibleSites([survey]),
  });
  assert.equal(model.availability, "live");
  assert.equal(model.items.length, 1);
  assert.equal(model.items[0].inferenceClaimed, false);
  assert.equal(model.items[0].unknownTreatedAsNo, false);
  assert.match(model.items[0].wheelchairLabel, /VERIFIED_YES/);
});

test("verified list requires active matching evidence and respects stale opt-in", async (t) => {
  const api = loadModule("lib/accessibility-survey-api.ts");
  const before = process.env.STATION_GRAPHQL_URL;
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  t.after(() => {
    if (before === undefined) delete process.env.STATION_GRAPHQL_URL;
    else process.env.STATION_GRAPHQL_URL = before;
  });
  const row = { id: "s", organizationId: "org", siteId: "site", surveyAt: "t", source: "MANUAL",
    surveyedBy: "ops", wheelchairAccess: "VERIFIED_YES", accessibleParking: "UNKNOWN",
    connectorReach: "UNKNOWN", approachPath: "UNKNOWN", lighting: "UNKNOWN", assistanceAvailable: "UNKNOWN",
    notes: null, status: "ACTIVE", stale: false, createdAt: "t" };
  const gate = { inferenceMode: "DISABLED", inferenceAllowed: false, surveyRecordingAllowed: true, unknownDistinctFromNo: true };
  for (const [change, includeStale, expected] of [
    [{}, false, "live"], [{ wheelchairAccess: "UNKNOWN" }, false, "unavailable"],
    [{ status: "RETIRED" }, false, "unavailable"], [{ organizationId: "other" }, false, "unavailable"],
    [{ stale: true }, false, "unavailable"], [{ stale: true }, true, "live"],
  ]) {
    const fetch = t.mock.method(globalThis, "fetch", async () => Response.json({ data: {
      accessibilitySurveyStatus: gate, verifiedWheelchairAccessibleSites: [{ ...row, ...change }],
    } }));
    assert.equal((await api.getAccessibilitySurveySnapshot({ organizationId: "org", includeStale })).state, expected);
    fetch.mock.restore();
  }
});
