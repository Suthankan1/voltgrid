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
  const localRequire = id => {
    if (id.startsWith("./")) {
      return loadTs(`${id.slice(2)}.ts`);
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { decodePathIdentifier } = loadTs("path-identifier.ts");
const {
  NAV_ITEMS,
  ROUTE_COMPATIBILITY_PLAN,
  buildCanonicalSessionHref,
  buildSessionHref,
  buildStationHref,
  resolveRouteMeta,
  sanitizeInternalReturnPath,
  sanitizeStationsReturnPath,
} = loadTs("routes.ts");

test("decodePathIdentifier decodes once and rejects malformed percent sequences", () => {
  assert.equal(decodePathIdentifier("CP%251"), "CP%1");
  assert.equal(decodePathIdentifier("TX%2F1"), "TX/1");
  assert.equal(decodePathIdentifier("%ZZ"), null);
  assert.equal(decodePathIdentifier("%E0%A4%A"), null);
});

test("route builders encode special and literal-percent identifiers safely", () => {
  assert.equal(buildStationHref("CP%1"), "/stations/CP%251");
  assert.equal(buildSessionHref("CP%1", "TX%1"), "/stations/CP%251/sessions/TX%251");
  assert.equal(buildCanonicalSessionHref("CP%1", "TX/1"), "/stations/CP%251/sessions/TX%2F1");
});

test("resolveRouteMeta handles static /stations/new, encoded dynamic routes, and malformed IDs", () => {
  const dirMeta = resolveRouteMeta("/stations");
  assert.equal(dirMeta.activeNav, "stations");
  assert.equal(dirMeta.contextNav, null);
  assert.deepEqual(dirMeta.breadcrumbs, [
    { label: "Overview", href: "/" },
    { label: "Charging stations", current: true },
  ]);

  const newMeta = resolveRouteMeta("/stations/new");
  assert.equal(newMeta.contextNav, "stations");
  assert.equal(newMeta.breadcrumbs[1]?.href, "/stations");
  assert.deepEqual(
    newMeta.breadcrumbs.map(b => b.label),
    ["Overview", "Stations", "Add station"],
  );

  const malformed = resolveRouteMeta("/stations/%ZZ");
  assert.equal(malformed.breadcrumbs[2]?.label, "Invalid station");

  const canonicalSession = resolveRouteMeta("/stations/CP%251/sessions/TX%251");
  assert.equal(canonicalSession.activeNav, "sessions");
  assert.equal(canonicalSession.breadcrumbs[2]?.href, "/stations/CP%251");
  assert.equal(canonicalSession.breadcrumbs[3]?.label, "TX%1");
});

test("sanitizeInternalReturnPath prevents open redirects and preserves safe queries", () => {
  assert.equal(sanitizeInternalReturnPath("/transactions?station=CP-1&page=1"), "/transactions?station=CP-1&page=1");
  assert.equal(sanitizeInternalReturnPath("/operations?status=OFFLINE"), "/operations?status=OFFLINE");
  assert.equal(sanitizeInternalReturnPath("https://evil.example/phish"), "/");
  assert.equal(sanitizeInternalReturnPath("//evil.example/phish"), "/");
  assert.equal(sanitizeInternalReturnPath("///evil.example/phish"), "/");
  assert.equal(sanitizeInternalReturnPath("/\\evil.example"), "/");
  assert.equal(sanitizeInternalReturnPath("javascript:alert(1)"), "/");
  assert.equal(sanitizeInternalReturnPath("/stations/CP-1\nHeader: bad"), "/");
  assert.equal(sanitizeInternalReturnPath(undefined, "/transactions"), "/transactions");

  assert.equal(sanitizeStationsReturnPath("/stations?status=OFFLINE"), "/stations?status=OFFLINE");
  assert.equal(sanitizeStationsReturnPath("/stations"), "/stations");
  assert.equal(sanitizeStationsReturnPath("/attention"), "/attention");
  assert.equal(sanitizeStationsReturnPath("/operations?status=OFFLINE"), null);
  assert.equal(sanitizeStationsReturnPath("https://evil.example/stations"), null);

  const attentionMeta = resolveRouteMeta("/attention");
  assert.equal(attentionMeta.activeNav, "attention");
  assert.equal(attentionMeta.breadcrumbs[1]?.label, "Needs attention");

  const promotionsMeta = resolveRouteMeta("/promotions");
  assert.equal(promotionsMeta.activeNav, "promotions");
  assert.equal(promotionsMeta.breadcrumbs[1]?.label, "Promotions");

  const v2gMeta = resolveRouteMeta("/v2g");
  assert.equal(v2gMeta.activeNav, "v2g");
  assert.equal(v2gMeta.breadcrumbs[1]?.label, "V2G / demand response");

  const ticketsMeta = resolveRouteMeta("/tickets");
  assert.equal(ticketsMeta.activeNav, "tickets");
  assert.equal(ticketsMeta.breadcrumbs[1]?.label, "Tickets");

  const gatewayMeta = resolveRouteMeta("/gateway");
  assert.equal(gatewayMeta.activeNav, "gateway");
  assert.equal(gatewayMeta.breadcrumbs[1]?.label, "Licensed gateway");

  const lankaqrMeta = resolveRouteMeta("/lankaqr");
  assert.equal(lankaqrMeta.activeNav, "lankaqr");
  assert.equal(lankaqrMeta.breadcrumbs[1]?.label, "LANKAQR");

  const fleetsMeta = resolveRouteMeta("/fleets");
  assert.equal(fleetsMeta.activeNav, "fleets");
  assert.equal(fleetsMeta.breadcrumbs[1]?.label, "Fleets");

  const riskMeta = resolveRouteMeta("/risk");
  assert.equal(riskMeta.activeNav, "risk");
  assert.equal(riskMeta.breadcrumbs[1]?.label, "Risk review");

  const slaMeta = resolveRouteMeta("/sla");
  assert.equal(slaMeta.activeNav, "sla");
  assert.equal(slaMeta.breadcrumbs[1]?.label, "SLA analytics");

  const allowancesMeta = resolveRouteMeta("/allowances");
  assert.equal(allowancesMeta.activeNav, "allowances");
  assert.equal(allowancesMeta.breadcrumbs[1]?.label, "Allowances");

  const maintenanceMeta = resolveRouteMeta("/maintenance");
  assert.equal(maintenanceMeta.activeNav, "maintenance");
  assert.equal(maintenanceMeta.breadcrumbs[1]?.label, "Maintenance");

  const reimbursementsMeta = resolveRouteMeta("/reimbursements");
  assert.equal(reimbursementsMeta.activeNav, "reimbursements");
  assert.equal(reimbursementsMeta.breadcrumbs[1]?.label, "Reimbursements");

  const commissioningMeta = resolveRouteMeta("/commissioning");
  assert.equal(commissioningMeta.activeNav, "commissioning");
  assert.equal(commissioningMeta.breadcrumbs[1]?.label, "Commissioning");

  const offlineMeta = resolveRouteMeta("/offline");
  assert.equal(offlineMeta.activeNav, "offline");
  assert.equal(offlineMeta.breadcrumbs[1]?.label, "Offline resilience");

  const complianceMeta = resolveRouteMeta("/compliance");
  assert.equal(complianceMeta.activeNav, "compliance");
  assert.equal(complianceMeta.breadcrumbs[1]?.label, "Compliance");

  const settlementMeta = resolveRouteMeta("/settlement");
  assert.equal(settlementMeta.activeNav, "settlement");
  assert.equal(settlementMeta.breadcrumbs[1]?.label, "Settlement");

  const smartchargingMeta = resolveRouteMeta("/smart-charging");
  assert.equal(smartchargingMeta.activeNav, "smart-charging");
  assert.equal(smartchargingMeta.breadcrumbs[1]?.label, "Smart charging");

  const roamingMeta = resolveRouteMeta("/roaming");
  assert.equal(roamingMeta.activeNav, "roaming");
  assert.equal(roamingMeta.breadcrumbs[1]?.label, "Roaming");

  const partnersMeta = resolveRouteMeta("/partners");
  assert.equal(partnersMeta.activeNav, "partners");
  assert.equal(partnersMeta.breadcrumbs[1]?.label, "Partners");

  const ocpiMeta = resolveRouteMeta("/ocpi");
  assert.equal(ocpiMeta.activeNav, "ocpi");
  assert.equal(ocpiMeta.breadcrumbs[1]?.label, "OCPI");

  const plugandchargeMeta = resolveRouteMeta("/plug-and-charge");
  assert.equal(plugandchargeMeta.activeNav, "plug-and-charge");
  assert.equal(plugandchargeMeta.breadcrumbs[1]?.label, "Plug & Charge");

  const privacyMeta = resolveRouteMeta("/privacy");
  assert.equal(privacyMeta.activeNav, "privacy");
  assert.equal(privacyMeta.breadcrumbs[1]?.label, "Privacy");

  const refundsMeta = resolveRouteMeta("/refunds");
  assert.equal(refundsMeta.activeNav, "refunds");
  assert.equal(refundsMeta.breadcrumbs[1]?.label, "Refunds");

  const hostsitesMeta = resolveRouteMeta("/host-sites");
  assert.equal(hostsitesMeta.activeNav, "host-sites");
  assert.equal(hostsitesMeta.breadcrumbs[1]?.label, "Host sites");

  const loadmanagementMeta = resolveRouteMeta("/load-management");
  assert.equal(loadmanagementMeta.activeNav, "load-management");
  assert.equal(loadmanagementMeta.breadcrumbs[1]?.label, "Load management");

  const tariffsMeta = resolveRouteMeta("/tariffs");
  assert.equal(tariffsMeta.activeNav, "tariffs");
  assert.equal(tariffsMeta.breadcrumbs[1]?.label, "Tariffs");

  const solarbessMeta = resolveRouteMeta("/solar-bess");
  assert.equal(solarbessMeta.activeNav, "solar-bess");
  assert.equal(solarbessMeta.breadcrumbs[1]?.label, "Solar / BESS");

  const micromobilityMeta = resolveRouteMeta("/micromobility");
  assert.equal(micromobilityMeta.activeNav, "micromobility");
  assert.equal(micromobilityMeta.breadcrumbs[1]?.label, "Micromobility");

  const diagMeta = resolveRouteMeta("/diagnostics");
  assert.equal(diagMeta.activeNav, "diagnostics");
  assert.equal(diagMeta.breadcrumbs[1]?.label, "Diagnostics");

  const helpMeta = resolveRouteMeta("/help");
  assert.equal(helpMeta.activeNav, "help");
  assert.equal(helpMeta.breadcrumbs[1]?.label, "Help");
});

test("route compatibility plan activates operator destinations cleanly", () => {
  for (const entry of ROUTE_COMPATIBILITY_PLAN) {
    if (
      entry.canonical === "/stations" ||
      entry.canonical === "/sessions" ||
      entry.canonical === "/stations/[stationId]/sessions/[sessionId]" ||
      entry.canonical === "/attention" ||
      entry.canonical === "/promotions" ||
      entry.canonical === "/v2g" ||
      entry.canonical === "/tickets" ||
      entry.canonical === "/gateway" ||
      entry.canonical === "/lankaqr" ||
      entry.canonical === "/fleets" ||
      entry.canonical === "/risk" ||
      entry.canonical === "/sla" ||
      entry.canonical === "/allowances" ||
      entry.canonical === "/maintenance" ||
      entry.canonical === "/reimbursements" ||
      entry.canonical === "/commissioning" ||
      entry.canonical === "/offline" ||
      entry.canonical === "/compliance" ||
      entry.canonical === "/settlement" ||
      entry.canonical === "/smart-charging" ||
      entry.canonical === "/roaming" ||
      entry.canonical === "/partners" ||
      entry.canonical === "/ocpi" ||
      entry.canonical === "/plug-and-charge" ||
      entry.canonical === "/privacy" ||
      entry.canonical === "/refunds" ||
      entry.canonical === "/host-sites" ||
      entry.canonical === "/load-management" ||
      entry.canonical === "/tariffs" ||
      entry.canonical === "/solar-bess" ||
      entry.canonical === "/micromobility" ||
      entry.canonical === "/diagnostics" ||
      entry.canonical === "/help"
    ) {
      assert.equal(entry.redirectActive, true);
    } else {
      assert.equal(entry.redirectActive, false, `unexpected redirect on ${entry.canonical}`);
    }
  }
  const activeNavTargets = NAV_ITEMS.filter(item => item.href !== null).map(item => item.href);
  assert.deepEqual(activeNavTargets, [
    "/",
    "/stations",
    "/sessions",
    "/attention",
    "/tickets",
    "/gateway",
    "/lankaqr",
    "/promotions",
    "/v2g",
    "/fleets",
    "/risk",
    "/sla",
    "/allowances",
    "/maintenance",
    "/reimbursements",
    "/commissioning",
    "/offline",
    "/compliance",
    "/settlement",
    "/smart-charging",
    "/roaming",
    "/partners",
    "/ocpi",
    "/plug-and-charge",
    "/privacy",
    "/refunds",
    "/host-sites",
    "/load-management",
    "/tariffs",
    "/solar-bess",
    "/micromobility",
    "/diagnostics",
    "/help",
  ]);
});
