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
    if (id === "./auth" || id === "./auth.ts") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      if (target.endsWith(".mjs")) {
        return require(target);
      }
      return loadTs(path.relative(libDir, `${target}.ts`));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const { interpretOperationalTicketPartnerMode } = loadTs("operational-tickets-policy.ts");
const {
  parseOperationalTicket,
  parseOperationalTicketPartnerMode,
} = loadTs("operational-tickets-api.ts");
const { buildOperationalTicketsModel } = loadTs("operational-tickets-model.ts");

const sampleTicket = {
  id: "tkt-1",
  organizationId: "org_a",
  referenceCode: "OPS-2026-0001",
  source: "OPERATOR_REPORT",
  severity: "HIGH",
  status: "OPEN",
  stationId: "CP%1",
  transactionId: null,
  connectorKey: null,
  subject: "Charger offline after storm",
  details: null,
  ownerSubjectId: "user-1",
  assigneeSubjectId: null,
  version: 1,
  createdAt: "2026-12-02T06:00:00Z",
  updatedAt: "2026-12-02T06:05:00Z",
  resolvedAt: null,
  closedAt: null,
  partnerIntegrationMode: "DISABLED",
};

test("partner mode interpretation stays fail-closed even when GraphQL claims ENABLED", () => {
  const honest = interpretOperationalTicketPartnerMode({
    partnerIntegrationMode: "DISABLED",
    partnerBridgeEnabled: false,
    observabilityAutoIntakeEnabled: false,
  });
  assert.equal(honest.partnerBridgeAllowed, false);
  assert.equal(honest.observabilityAutoIntakeAllowed, false);
  assert.equal(honest.partnerModeLabel, "DISABLED");

  const suspicious = interpretOperationalTicketPartnerMode({
    partnerIntegrationMode: "ENABLED",
    partnerBridgeEnabled: true,
    observabilityAutoIntakeEnabled: true,
  });
  assert.equal(suspicious.partnerBridgeAllowed, false);
  assert.equal(suspicious.observabilityAutoIntakeAllowed, false);
  assert.equal(suspicious.partnerModeLabel, "DISABLED");
  assert.match(suspicious.detail, /DISABLED/);
});

test("ticket parsers reject malformed payloads", () => {
  assert.equal(parseOperationalTicketPartnerMode(null), null);
  assert.equal(parseOperationalTicket({ ...sampleTicket, status: "PENDING" }), null);
  assert.ok(parseOperationalTicket(sampleTicket));
});

test("buildOperationalTicketsModel surfaces empty, live, and unavailable without inventing rows", () => {
  const unavailable = buildOperationalTicketsModel({
    state: "unavailable",
    message: "Operations API is not configured.",
  });
  assert.equal(unavailable.availability, "unavailable");
  assert.equal(unavailable.openCount, null);
  assert.equal(unavailable.items.length, 0);

  const empty = buildOperationalTicketsModel({
    state: "live",
    partnerMode: {
      partnerIntegrationMode: "DISABLED",
      partnerBridgeEnabled: false,
      observabilityAutoIntakeEnabled: false,
    },
    tickets: [],
  });
  assert.equal(empty.availability, "empty");
  assert.equal(empty.openCount, 0);
  assert.equal(empty.assignedCount, 0);

  const live = buildOperationalTicketsModel({
    state: "live",
    partnerMode: {
      partnerIntegrationMode: "DISABLED",
      partnerBridgeEnabled: false,
      observabilityAutoIntakeEnabled: false,
    },
    tickets: [
      sampleTicket,
      {
        ...sampleTicket,
        id: "tkt-2",
        referenceCode: "OPS-2026-0002",
        status: "ASSIGNED",
        assigneeSubjectId: "user-2",
        partnerIntegrationMode: "ENABLED",
      },
    ],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.openCount, 1);
  assert.equal(live.assignedCount, 1);
  assert.equal(live.items[0].stationHref, "/stations/CP%251?returnTo=%2Ftickets");
  assert.equal(live.items[1].partnerClaimHonest, false);
});
