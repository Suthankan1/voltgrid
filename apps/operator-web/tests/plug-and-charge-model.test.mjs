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
    if (id === "@/lib/auth" || id.endsWith("/auth") || id === "./auth") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))),
      );
    }
    return require(id);
  };
  vm.runInThisContext(
    `(function(exports, require, module) {\n${outputText}\n})`,
  )(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/plug-and-charge-policy.ts");
const { parsePlugAndChargeCertificate, parsePlugAndChargeStatus } = loadModule(
  "lib/plug-and-charge-api.ts",
);
const { buildPlugAndChargeModel } = loadModule("lib/plug-and-charge-model.ts");

const sampleCert = {
  id: "cert-1",
  organizationId: "org_a",
  kind: "CONTRACT",
  subjectIdentity: "PCID:1",
  fingerprintSha256: "abc",
  issuerFingerprintSha256: "def",
  notBefore: "2026-01-01T00:00:00Z",
  notAfter: "2027-01-01T00:00:00Z",
  status: "VERIFIED_SANDBOX",
  chainValid: true,
  revoked: false,
  productionActivated: false,
  verificationNote: "sandbox ok",
  version: 1,
  createdAt: "2026-12-02T06:00:00Z",
  updatedAt: "2026-12-02T06:00:00Z",
};

test("production Plug & Charge stays disabled", () => {
  assert.equal(policy.PLUG_AND_CHARGE_ACTIVATION_MODE, "DISABLED");
  assert.equal(policy.mayActivatePlugAndChargeProduction(), false);
  assert.equal(policy.mayIssueProductionCertificates(), false);
  assert.equal(
    policy.mayAuthorizeLivePlugAndChargeSession({
      status: "VERIFIED_SANDBOX",
      productionActivated: true,
    }),
    false,
  );
});

test("interpretPlugAndChargeStatus stays fail-closed", () => {
  const suspicious = policy.interpretPlugAndChargeStatus({
    activationMode: "ENABLED",
    productionActivationAllowed: true,
    productionCertificateIssuanceAllowed: true,
    liveSessionAuthorizationAllowed: true,
    sandboxRegistrationAllowed: true,
  });
  assert.equal(suspicious.productionActivationAllowed, false);
  assert.equal(suspicious.liveSessionAuthorizationAllowed, false);
  assert.equal(suspicious.activationModeLabel, "DISABLED");
  assert.equal(suspicious.sandboxRegistrationAllowed, true);
});

test("parsers and model withhold production claims", () => {
  assert.equal(parsePlugAndChargeStatus(null), null);
  assert.ok(parsePlugAndChargeCertificate(sampleCert));
  const live = buildPlugAndChargeModel({
    state: "live",
    status: {
      activationMode: "DISABLED",
      productionActivationAllowed: false,
      productionCertificateIssuanceAllowed: false,
      liveSessionAuthorizationAllowed: false,
      sandboxRegistrationAllowed: true,
    },
    certificates: [{ ...sampleCert, productionActivated: true }],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.certificates[0].productionActivated, false);
  assert.equal(live.certificates[0].productionClaimHonest, false);
});
