import { getAuthHeaders } from "./auth";
import type { PrivacyRetentionStatusLike } from "./privacy-retention-policy";

/** Default dry-run window for operator chrome (count-only). */
export const PRIVACY_RETENTION_DRY_RUN_HOURS = 720;

export type PrivacyRetentionDryRun = {
  organizationId: string;
  dataset: string;
  retentionWindowHours: number;
  candidateCount: number;
  rowsDeleted: boolean;
  note: string;
};

export type PrivacyRetentionSnapshot =
  | {
      state: "live";
      status: PrivacyRetentionStatusLike;
      dryRun: PrivacyRetentionDryRun | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const PRIVACY_RETENTION_QUERY = `
  query OperatorPrivacyRetention($organizationId: ID!, $retentionWindowHours: Int!) {
    privacyRetentionStatus(organizationId: $organizationId) {
      counselVerificationMode
      destructivePersonalDataPurgeAllowed
      dryRunAllowed
      inventoryDocumented
    }
    dryRunPublishedOutboxRetention(
      organizationId: $organizationId
      retentionWindowHours: $retentionWindowHours
    ) {
      organizationId
      dataset
      retentionWindowHours
      candidateCount
      rowsDeleted
      note
    }
  }
`;

export function parsePrivacyRetentionStatus(
  value: unknown,
): PrivacyRetentionStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.counselVerificationMode !== "string" ||
    typeof node.destructivePersonalDataPurgeAllowed !== "boolean" ||
    typeof node.dryRunAllowed !== "boolean" ||
    typeof node.inventoryDocumented !== "boolean"
  ) {
    return null;
  }
  return {
    counselVerificationMode: node.counselVerificationMode,
    destructivePersonalDataPurgeAllowed: node.destructivePersonalDataPurgeAllowed,
    dryRunAllowed: node.dryRunAllowed,
    inventoryDocumented: node.inventoryDocumented,
  };
}

export function parsePrivacyRetentionDryRun(
  value: unknown,
): PrivacyRetentionDryRun | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.organizationId !== "string" ||
    typeof node.dataset !== "string" ||
    typeof node.retentionWindowHours !== "number" ||
    typeof node.candidateCount !== "number" ||
    typeof node.rowsDeleted !== "boolean" ||
    typeof node.note !== "string"
  ) {
    return null;
  }
  return {
    organizationId: node.organizationId,
    dataset: node.dataset,
    retentionWindowHours: node.retentionWindowHours,
    candidateCount: node.candidateCount,
    rowsDeleted: node.rowsDeleted,
    note: node.note,
  };
}

/**
 * Loads ADM-02 privacy retention status + count-only outbox dry-run.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getPrivacyRetentionSnapshot(
  organizationId: string | null | undefined,
  retentionWindowHours: number = PRIVACY_RETENTION_DRY_RUN_HOURS,
): Promise<PrivacyRetentionSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load privacy retention status.",
    };
  }
  if (!Number.isFinite(retentionWindowHours) || retentionWindowHours <= 0) {
    return {
      state: "unavailable",
      message: "Retention dry-run window must be a positive number of hours.",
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
        query: PRIVACY_RETENTION_QUERY,
        variables: { organizationId, retentionWindowHours },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Privacy retention data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        privacyRetentionStatus?: unknown;
        dryRunPublishedOutboxRetention?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Privacy retention data could not be loaded. Try again shortly.",
      };
    }

    const status = parsePrivacyRetentionStatus(payload.data?.privacyRetentionStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Privacy retention data could not be loaded. Try again shortly.",
      };
    }

    const dryRunRaw = payload.data?.dryRunPublishedOutboxRetention;
    const dryRun =
      dryRunRaw === undefined || dryRunRaw === null
        ? null
        : parsePrivacyRetentionDryRun(dryRunRaw);
    if (dryRunRaw !== undefined && dryRunRaw !== null && !dryRun) {
      return {
        state: "unavailable",
        message: "Privacy retention data could not be loaded. Try again shortly.",
      };
    }

    return { state: "live", status, dryRun };
  } catch {
    return {
      state: "unavailable",
      message: "Privacy retention data could not be loaded. Try again shortly.",
    };
  }
}
