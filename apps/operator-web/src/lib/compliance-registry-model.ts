import type {
  CommercialActivationEvaluation,
  ComplianceAuthorityRecord,
  ComplianceRegistrySnapshot,
} from "./compliance-registry-api";
import {
  interpretComplianceRegistryStatus,
  type ComplianceRegistryGateInterpretation,
} from "./compliance-registry-policy";

export type ComplianceRegistryAvailability = "live" | "unavailable" | "empty";

export type ComplianceAuthorityPresentation = {
  id: string;
  authorityType: string;
  issuer: string;
  legalSourceId: string;
  reviewStatus: string;
  effectiveFrom: string;
  expiresAt: string | null;
  counselVerifiedClaim: boolean;
  counselVerifiedHonest: boolean;
  scopeLabel: string;
  createdAt: string;
};

export type ComplianceRegistryPresentationModel = {
  availability: ComplianceRegistryAvailability;
  errorMessage: string | null;
  gate: ComplianceRegistryGateInterpretation;
  recordCount: number | null;
  activationAllowed: boolean;
  activationReason: string | null;
  items: ComplianceAuthorityPresentation[];
};

function toItem(record: ComplianceAuthorityRecord): ComplianceAuthorityPresentation {
  const scopeParts = [
    record.siteId ? `site:${record.siteId}` : null,
    record.stationId ? `station:${record.stationId}` : null,
  ].filter(Boolean);
  return {
    id: record.id,
    authorityType: record.authorityType,
    issuer: record.issuer,
    legalSourceId: record.legalSourceId,
    reviewStatus: record.reviewStatus,
    effectiveFrom: record.effectiveFrom,
    expiresAt: record.expiresAt,
    counselVerifiedClaim: record.legalSourceCounselVerified,
    // Fail-closed: UI never treats counsel-verified claims as honest while mode is UNVERIFIED.
    counselVerifiedHonest: false,
    scopeLabel: scopeParts.length > 0 ? scopeParts.join(" · ") : "organization",
    createdAt: record.createdAt,
  };
}

/**
 * Builds ADM-01 compliance presentation without inventing counsel verification
 * or commercial activation allowance.
 */
export function buildComplianceRegistryModel(
  snapshot: ComplianceRegistrySnapshot,
): ComplianceRegistryPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretComplianceRegistryStatus(null),
      recordCount: null,
      activationAllowed: false,
      activationReason: null,
      items: [],
    };
  }

  const gate = interpretComplianceRegistryStatus(snapshot.status);
  const activation: CommercialActivationEvaluation | null = snapshot.activation;
  // Fail-closed: never surface activation as allowed in this residual UI.
  const activationAllowed = false;
  const activationReason =
    activation == null
      ? "Commercial activation evaluation unavailable — treated as withheld."
      : activation.allowed
        ? `${activation.reasonCode}: GraphQL allowed=true ignored; commercial activation stays withheld.`
        : `${activation.reasonCode}${activation.detail ? ` — ${activation.detail}` : ""}`;

  if (snapshot.records.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      recordCount: 0,
      activationAllowed,
      activationReason,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    recordCount: snapshot.records.length,
    activationAllowed,
    activationReason,
    items: snapshot.records.map(toItem),
  };
}
