import { getAuthHeaders } from "./auth";
import type { PromotionStatusLike } from "./promotion-policy";

export type PromotionRule = {
  id: string;
  organizationId: string;
  siteId: string | null;
  kind: string;
  disclosureText: string;
  percentOff: string | null;
  effectiveFrom: string;
  effectiveTo: string | null;
  status: string;
  liveApplicationAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type PromotionSnapshot =
  | {
      state: "live";
      status: PromotionStatusLike;
      rules: PromotionRule[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const PROMOTION_QUERY = `
  query OperatorPromotionRules($organizationId: ID!) {
    promotionStatus(organizationId: $organizationId) {
      applicationMode
      liveApplicationAllowed
      sandboxPublishAllowed
      historicBillMutationAllowed
    }
    promotionRules(organizationId: $organizationId) {
      id
      organizationId
      siteId
      kind
      disclosureText
      percentOff
      effectiveFrom
      effectiveTo
      status
      liveApplicationAuthorized
      note
      version
      createdAt
      updatedAt
    }
  }
`;

export function parsePromotionStatus(value: unknown): PromotionStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.applicationMode !== "string" ||
    typeof node.liveApplicationAllowed !== "boolean" ||
    typeof node.sandboxPublishAllowed !== "boolean" ||
    typeof node.historicBillMutationAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    applicationMode: node.applicationMode,
    liveApplicationAllowed: node.liveApplicationAllowed,
    sandboxPublishAllowed: node.sandboxPublishAllowed,
    historicBillMutationAllowed: node.historicBillMutationAllowed,
  };
}

export function parsePromotionRule(value: unknown): PromotionRule | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.kind !== "string" ||
    typeof node.disclosureText !== "string" ||
    typeof node.effectiveFrom !== "string" ||
    typeof node.status !== "string" ||
    typeof node.liveApplicationAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    !(node.siteId === null || typeof node.siteId === "string") ||
    !(node.percentOff === null || typeof node.percentOff === "string") ||
    !(node.effectiveTo === null || typeof node.effectiveTo === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    kind: node.kind,
    disclosureText: node.disclosureText,
    percentOff: node.percentOff,
    effectiveFrom: node.effectiveFrom,
    effectiveTo: node.effectiveTo,
    status: node.status,
    liveApplicationAuthorized: node.liveApplicationAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads PAY-07 promotion status + sandbox rules.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getPromotionSnapshot(
  organizationId: string | null | undefined,
): Promise<PromotionSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load promotion rules.",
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
        query: PROMOTION_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Promotion data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        promotionStatus?: unknown;
        promotionRules?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Promotion data could not be loaded. Try again shortly.",
      };
    }

    const status = parsePromotionStatus(payload.data?.promotionStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Promotion data could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.promotionRules)) {
      return {
        state: "unavailable",
        message: "Promotion data could not be loaded. Try again shortly.",
      };
    }

    const rules: PromotionRule[] = [];
    for (const raw of payload.data.promotionRules) {
      const parsed = parsePromotionRule(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Promotion data could not be loaded. Try again shortly.",
        };
      }
      rules.push(parsed);
    }

    return { state: "live", status, rules };
  } catch {
    return {
      state: "unavailable",
      message: "Promotion data could not be loaded. Try again shortly.",
    };
  }
}
