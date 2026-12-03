import { getAuthHeaders } from "./auth";

export type PlugAndChargeStatus = {
  activationMode: string;
  productionActivationAllowed: boolean;
  productionCertificateIssuanceAllowed: boolean;
  liveSessionAuthorizationAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
};

export type PlugAndChargeCertificate = {
  id: string;
  organizationId: string;
  kind: string;
  subjectIdentity: string;
  fingerprintSha256: string;
  issuerFingerprintSha256: string;
  notBefore: string;
  notAfter: string;
  status: string;
  chainValid: boolean;
  revoked: boolean;
  productionActivated: boolean;
  verificationNote: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type PlugAndChargeSnapshot =
  | {
      state: "live";
      status: PlugAndChargeStatus;
      certificates: PlugAndChargeCertificate[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const PLUG_AND_CHARGE_QUERY = `
  query OperatorPlugAndCharge($organizationId: ID!) {
    plugAndChargeStatus(organizationId: $organizationId) {
      activationMode
      productionActivationAllowed
      productionCertificateIssuanceAllowed
      liveSessionAuthorizationAllowed
      sandboxRegistrationAllowed
    }
    plugAndChargeCertificates(organizationId: $organizationId) {
      id
      organizationId
      kind
      subjectIdentity
      fingerprintSha256
      issuerFingerprintSha256
      notBefore
      notAfter
      status
      chainValid
      revoked
      productionActivated
      verificationNote
      version
      createdAt
      updatedAt
    }
  }
`;

export function parsePlugAndChargeStatus(value: unknown): PlugAndChargeStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.activationMode !== "string" ||
    typeof node.productionActivationAllowed !== "boolean" ||
    typeof node.productionCertificateIssuanceAllowed !== "boolean" ||
    typeof node.liveSessionAuthorizationAllowed !== "boolean" ||
    typeof node.sandboxRegistrationAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    activationMode: node.activationMode,
    productionActivationAllowed: node.productionActivationAllowed,
    productionCertificateIssuanceAllowed: node.productionCertificateIssuanceAllowed,
    liveSessionAuthorizationAllowed: node.liveSessionAuthorizationAllowed,
    sandboxRegistrationAllowed: node.sandboxRegistrationAllowed,
  };
}

export function parsePlugAndChargeCertificate(
  value: unknown,
): PlugAndChargeCertificate | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.kind !== "string" ||
    typeof node.subjectIdentity !== "string" ||
    typeof node.fingerprintSha256 !== "string" ||
    typeof node.issuerFingerprintSha256 !== "string" ||
    typeof node.notBefore !== "string" ||
    typeof node.notAfter !== "string" ||
    typeof node.status !== "string" ||
    typeof node.chainValid !== "boolean" ||
    typeof node.revoked !== "boolean" ||
    typeof node.productionActivated !== "boolean" ||
    typeof node.verificationNote !== "string" ||
    typeof node.version !== "number" ||
    !Number.isFinite(node.version) ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    kind: node.kind,
    subjectIdentity: node.subjectIdentity,
    fingerprintSha256: node.fingerprintSha256,
    issuerFingerprintSha256: node.issuerFingerprintSha256,
    notBefore: node.notBefore,
    notAfter: node.notAfter,
    status: node.status,
    chainValid: node.chainValid,
    revoked: node.revoked,
    productionActivated: node.productionActivated,
    verificationNote: node.verificationNote,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads INT-04 Plug & Charge status + sandbox certificates (fingerprints only).
 */
export async function getPlugAndChargeSnapshot(
  organizationId?: string | null,
): Promise<PlugAndChargeSnapshot> {
  const org = organizationId?.trim() || "";
  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load Plug & Charge status.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: PLUG_AND_CHARGE_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Plug & Charge status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        plugAndChargeStatus?: unknown;
        plugAndChargeCertificates?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Plug & Charge status could not be loaded. Try again shortly.",
      };
    }

    const status = parsePlugAndChargeStatus(payload.data?.plugAndChargeStatus);
    if (!status || !Array.isArray(payload.data?.plugAndChargeCertificates)) {
      return {
        state: "unavailable",
        message: "Plug & Charge status could not be loaded. Try again shortly.",
      };
    }

    const certificates: PlugAndChargeCertificate[] = [];
    for (const raw of payload.data.plugAndChargeCertificates) {
      const parsed = parsePlugAndChargeCertificate(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Plug & Charge status could not be loaded. Try again shortly.",
        };
      }
      certificates.push(parsed);
    }

    return { state: "live", status, certificates };
  } catch {
    return {
      state: "unavailable",
      message: "Plug & Charge status could not be loaded. Try again shortly.",
    };
  }
}
