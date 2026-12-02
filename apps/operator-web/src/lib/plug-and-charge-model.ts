import type {
  PlugAndChargeCertificate,
  PlugAndChargeSnapshot,
} from "./plug-and-charge-api";
import {
  interpretPlugAndChargeStatus,
  type PlugAndChargeGateInterpretation,
} from "./plug-and-charge-policy";

export type PlugAndChargeAvailability = "live" | "unavailable" | "empty";

export type PlugAndChargeCertificatePresentation = {
  id: string;
  kind: string;
  subjectIdentity: string;
  fingerprintSha256: string;
  status: string;
  chainValid: boolean;
  revoked: boolean;
  verificationNote: string;
  createdAt: string;
  productionActivated: boolean;
  productionClaimHonest: boolean;
};

export type PlugAndChargePresentationModel = {
  availability: PlugAndChargeAvailability;
  errorMessage: string | null;
  gate: PlugAndChargeGateInterpretation;
  sandboxRegistrationAllowed: boolean;
  certificates: PlugAndChargeCertificatePresentation[];
};

function toCert(cert: PlugAndChargeCertificate): PlugAndChargeCertificatePresentation {
  return {
    id: cert.id,
    kind: cert.kind,
    subjectIdentity: cert.subjectIdentity,
    fingerprintSha256: cert.fingerprintSha256,
    status: cert.status,
    chainValid: cert.chainValid,
    revoked: cert.revoked,
    verificationNote: cert.verificationNote,
    createdAt: cert.createdAt,
    productionActivated: false,
    productionClaimHonest: cert.productionActivated === false,
  };
}

/**
 * Builds INT-04 Plug & Charge presentation without enabling production activation.
 */
export function buildPlugAndChargeModel(
  snapshot: PlugAndChargeSnapshot,
): PlugAndChargePresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretPlugAndChargeStatus(null),
      sandboxRegistrationAllowed: false,
      certificates: [],
    };
  }

  const gate = interpretPlugAndChargeStatus(snapshot.status);
  if (snapshot.certificates.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      sandboxRegistrationAllowed: gate.sandboxRegistrationAllowed,
      certificates: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    sandboxRegistrationAllowed: gate.sandboxRegistrationAllowed,
    certificates: snapshot.certificates.map(toCert),
  };
}
