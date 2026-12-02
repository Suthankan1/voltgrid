import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");

const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  const localRequire = id => {
    if (id.startsWith("./")) {
      return loadTs(`${id.slice(2)}.ts`.replace(/\.ts\.ts$/, ".ts"));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  return mod.exports;
}

const {
  HARDWARE_VERIFICATION_MODE,
  interpretConnectorCapabilityGate,
  mayClaimHardwareVerified,
  mayInventMissingRatings,
  normalizeOptionalCapabilityText,
  normalizeOptionalPositiveNumber,
  normalizePowerType,
} = loadTs("connector-capability-policy.ts");

const { buildConnectorCapabilityPresentation } = loadTs("connector-capability-model.ts");

test("CORE-03 hardware verification stays DISABLED and never invents ratings", () => {
  assert.equal(HARDWARE_VERIFICATION_MODE, "DISABLED");
  assert.equal(mayClaimHardwareVerified(), false);
  assert.equal(mayInventMissingRatings(), false);
});

test("interpretConnectorCapabilityGate fail-closes ENABLED GraphQL echoes", () => {
  const gate = interpretConnectorCapabilityGate({
    hardwareVerificationMode: "ENABLED",
    hardwareVerificationEnabled: true,
    commercialActivationWired: true,
  });
  assert.equal(gate.hardwareVerificationMode, "DISABLED");
  assert.equal(gate.hardwareVerificationEnabled, false);
  assert.equal(gate.commercialActivationWired, false);
  assert.match(gate.detail, /DISABLED/);
});

test("blank capability fields normalize to unknown null", () => {
  assert.equal(normalizeOptionalCapabilityText("  "), null);
  assert.equal(normalizeOptionalCapabilityText("CCS2"), "CCS2");
  assert.equal(normalizeOptionalPositiveNumber(""), null);
  assert.equal(normalizeOptionalPositiveNumber("0"), null);
  assert.equal(normalizeOptionalPositiveNumber("-1"), null);
  assert.equal(normalizeOptionalPositiveNumber("32"), 32);
  assert.equal(normalizePowerType(""), null);
  assert.equal(normalizePowerType("ac"), "AC");
  assert.equal(normalizePowerType("DC"), "DC");
  assert.equal(normalizePowerType("mixed"), null);
});

test("buildConnectorCapabilityPresentation keeps null ratings Unknown", () => {
  const presentation = buildConnectorCapabilityPresentation({
    evseId: 1,
    connectorId: 1,
    status: "AVAILABLE",
    statusUpdatedAt: "2026-12-02T08:00:00Z",
    connectorStandard: null,
    powerType: null,
    ratedCurrentAmps: null,
    ratedPowerKw: null,
    capabilitySource: null,
    capabilityVerifiedAt: null,
    capabilityVersion: 0,
  });
  assert.equal(presentation.connectorStandardLabel, "Unknown");
  assert.equal(presentation.powerTypeLabel, "Unknown");
  assert.equal(presentation.ratedCurrentLabel, "Unknown");
  assert.equal(presentation.ratedPowerLabel, "Unknown");
  assert.equal(presentation.hardwareVerificationLabel, "DISABLED");
  assert.equal(presentation.fields.capabilityVersion, 0);
});
