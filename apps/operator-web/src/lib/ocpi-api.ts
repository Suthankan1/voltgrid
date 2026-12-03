import { getAuthHeaders } from "./auth";
import type { OcpiStatusLike } from "./ocpi-policy";

export type OcpiCredentialHandshake = {
  id: string;
  organizationId: string;
  role: string;
  partnerPartyId: string;
  targetVersion: string;
  compat221Requested: boolean;
  tokenAFingerprintSha256: string;
  tokenCFingerprintSha256: string | null;
  modulesAdvertised: string[];
  modulesLiveEnabled: string[];
  status: string;
  liveSyncAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type OcpiSnapshot =
  | {
      state: "live";
      status: OcpiStatusLike;
      handshakes: OcpiCredentialHandshake[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const OCPI_QUERY = `
  query OperatorOcpiReadiness($organizationId: ID!) {
    ocpiStatus(organizationId: $organizationId) {
      activationMode
      targetVersion
      compatVersion
      livePartnerSyncAllowed
      sandboxNegotiationAllowed
      advertisedModules
    }
    ocpiCredentialHandshakes(organizationId: $organizationId) {
      id
      organizationId
      role
      partnerPartyId
      targetVersion
      compat221Requested
      tokenAFingerprintSha256
      tokenCFingerprintSha256
      modulesAdvertised
      modulesLiveEnabled
      status
      liveSyncAuthorized
      note
      version
      createdAt
      updatedAt
    }
  }
`;

export function parseOcpiStatus(value: unknown): OcpiStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.activationMode !== "string" ||
    typeof node.targetVersion !== "string" ||
    typeof node.compatVersion !== "string" ||
    typeof node.livePartnerSyncAllowed !== "boolean" ||
    typeof node.sandboxNegotiationAllowed !== "boolean" ||
    !Array.isArray(node.advertisedModules)
  ) {
    return null;
  }
  const advertisedModules: string[] = [];
  for (const raw of node.advertisedModules) {
    if (typeof raw !== "string") return null;
    advertisedModules.push(raw);
  }
  return {
    activationMode: node.activationMode,
    targetVersion: node.targetVersion,
    compatVersion: node.compatVersion,
    livePartnerSyncAllowed: node.livePartnerSyncAllowed,
    sandboxNegotiationAllowed: node.sandboxNegotiationAllowed,
    advertisedModules,
  };
}

export function parseOcpiCredentialHandshake(
  value: unknown,
): OcpiCredentialHandshake | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.role !== "string" ||
    typeof node.partnerPartyId !== "string" ||
    typeof node.targetVersion !== "string" ||
    typeof node.compat221Requested !== "boolean" ||
    typeof node.tokenAFingerprintSha256 !== "string" ||
    typeof node.status !== "string" ||
    typeof node.liveSyncAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    !(node.tokenCFingerprintSha256 === null || typeof node.tokenCFingerprintSha256 === "string") ||
    !Array.isArray(node.modulesAdvertised) ||
    !Array.isArray(node.modulesLiveEnabled)
  ) {
    return null;
  }
  const modulesAdvertised: string[] = [];
  for (const raw of node.modulesAdvertised) {
    if (typeof raw !== "string") return null;
    modulesAdvertised.push(raw);
  }
  const modulesLiveEnabled: string[] = [];
  for (const raw of node.modulesLiveEnabled) {
    if (typeof raw !== "string") return null;
    modulesLiveEnabled.push(raw);
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    role: node.role,
    partnerPartyId: node.partnerPartyId,
    targetVersion: node.targetVersion,
    compat221Requested: node.compat221Requested,
    tokenAFingerprintSha256: node.tokenAFingerprintSha256,
    tokenCFingerprintSha256: node.tokenCFingerprintSha256,
    modulesAdvertised,
    modulesLiveEnabled,
    status: node.status,
    liveSyncAuthorized: node.liveSyncAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads INT-01 OCPI status + sandbox credential handshakes.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getOcpiSnapshot(
  organizationId: string | null | undefined,
): Promise<OcpiSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load OCPI readiness.",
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
        query: OCPI_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "OCPI data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        ocpiStatus?: unknown;
        ocpiCredentialHandshakes?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "OCPI data could not be loaded. Try again shortly.",
      };
    }

    const status = parseOcpiStatus(payload.data?.ocpiStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "OCPI data could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.ocpiCredentialHandshakes)) {
      return {
        state: "unavailable",
        message: "OCPI data could not be loaded. Try again shortly.",
      };
    }

    const handshakes: OcpiCredentialHandshake[] = [];
    for (const raw of payload.data.ocpiCredentialHandshakes) {
      const parsed = parseOcpiCredentialHandshake(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "OCPI data could not be loaded. Try again shortly.",
        };
      }
      handshakes.push(parsed);
    }

    return { state: "live", status, handshakes };
  } catch {
    return {
      state: "unavailable",
      message: "OCPI data could not be loaded. Try again shortly.",
    };
  }
}
