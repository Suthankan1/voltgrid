import { getAuthHeaders } from "./auth";

export type PartnerClientStatus = "DRAFT" | "SANDBOX_READY" | "REVOKED" | "SUPERSEDED";
export type PartnerWebhookStatus = "DRAFT" | "SANDBOX_READY" | "DISABLED" | "SUPERSEDED";

export type PartnerApiStatus = {
  activationMode: string;
  livePartnerTrafficAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
  maxQuotaPerMinute: number;
  allowedScopes: string[];
  allowedEvents: string[];
};

export type PartnerApiClient = {
  id: string;
  organizationId: string;
  clientKeyId: string;
  keyFingerprintSha256: string;
  scopes: string[];
  quotaPerMinute: number;
  status: PartnerClientStatus;
  liveTrafficAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type PartnerWebhookSubscription = {
  id: string;
  organizationId: string;
  clientId: string;
  targetUrl: string;
  signingSecretFingerprintSha256: string;
  eventTypes: string[];
  status: PartnerWebhookStatus;
  liveDeliveryAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type PartnerApiSnapshot =
  | {
      state: "live";
      status: PartnerApiStatus;
      clients: PartnerApiClient[];
      webhooks: PartnerWebhookSubscription[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const PARTNER_API_QUERY = `
  query OperatorPartnerApi($organizationId: ID!) {
    partnerApiStatus(organizationId: $organizationId) {
      activationMode
      livePartnerTrafficAllowed
      sandboxRegistrationAllowed
      maxQuotaPerMinute
      allowedScopes
      allowedEvents
    }
    partnerApiClients(organizationId: $organizationId) {
      id
      organizationId
      clientKeyId
      keyFingerprintSha256
      scopes
      quotaPerMinute
      status
      liveTrafficAuthorized
      note
      version
      createdAt
      updatedAt
    }
    partnerWebhookSubscriptions(organizationId: $organizationId) {
      id
      organizationId
      clientId
      targetUrl
      signingSecretFingerprintSha256
      eventTypes
      status
      liveDeliveryAuthorized
      note
      version
      createdAt
      updatedAt
    }
  }
`;

const CLIENT_STATUSES = new Set<PartnerClientStatus>([
  "DRAFT",
  "SANDBOX_READY",
  "REVOKED",
  "SUPERSEDED",
]);
const WEBHOOK_STATUSES = new Set<PartnerWebhookStatus>([
  "DRAFT",
  "SANDBOX_READY",
  "DISABLED",
  "SUPERSEDED",
]);

export function parsePartnerApiStatus(value: unknown): PartnerApiStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.activationMode !== "string" ||
    typeof node.livePartnerTrafficAllowed !== "boolean" ||
    typeof node.sandboxRegistrationAllowed !== "boolean" ||
    typeof node.maxQuotaPerMinute !== "number" ||
    !Number.isFinite(node.maxQuotaPerMinute) ||
    !Array.isArray(node.allowedScopes) ||
    !node.allowedScopes.every((s) => typeof s === "string") ||
    !Array.isArray(node.allowedEvents) ||
    !node.allowedEvents.every((s) => typeof s === "string")
  ) {
    return null;
  }
  return {
    activationMode: node.activationMode,
    livePartnerTrafficAllowed: node.livePartnerTrafficAllowed,
    sandboxRegistrationAllowed: node.sandboxRegistrationAllowed,
    maxQuotaPerMinute: node.maxQuotaPerMinute,
    allowedScopes: node.allowedScopes as string[],
    allowedEvents: node.allowedEvents as string[],
  };
}

export function parsePartnerApiClient(value: unknown): PartnerApiClient | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.clientKeyId !== "string" ||
    typeof node.keyFingerprintSha256 !== "string" ||
    !Array.isArray(node.scopes) ||
    !node.scopes.every((s) => typeof s === "string") ||
    typeof node.quotaPerMinute !== "number" ||
    !Number.isFinite(node.quotaPerMinute) ||
    typeof node.status !== "string" ||
    !CLIENT_STATUSES.has(node.status as PartnerClientStatus) ||
    typeof node.liveTrafficAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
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
    clientKeyId: node.clientKeyId,
    keyFingerprintSha256: node.keyFingerprintSha256,
    scopes: node.scopes as string[],
    quotaPerMinute: node.quotaPerMinute,
    status: node.status as PartnerClientStatus,
    liveTrafficAuthorized: node.liveTrafficAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

export function parsePartnerWebhookSubscription(
  value: unknown,
): PartnerWebhookSubscription | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.clientId !== "string" ||
    typeof node.targetUrl !== "string" ||
    typeof node.signingSecretFingerprintSha256 !== "string" ||
    !Array.isArray(node.eventTypes) ||
    !node.eventTypes.every((s) => typeof s === "string") ||
    typeof node.status !== "string" ||
    !WEBHOOK_STATUSES.has(node.status as PartnerWebhookStatus) ||
    typeof node.liveDeliveryAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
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
    clientId: node.clientId,
    targetUrl: node.targetUrl,
    signingSecretFingerprintSha256: node.signingSecretFingerprintSha256,
    eventTypes: node.eventTypes as string[],
    status: node.status as PartnerWebhookStatus,
    liveDeliveryAuthorized: node.liveDeliveryAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads INT-03 partner API status, sandbox clients, and webhook subscriptions.
 */
export async function getPartnerApiSnapshot(
  organizationId?: string | null,
): Promise<PartnerApiSnapshot> {
  const org = organizationId?.trim() || "";
  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load partner API status.",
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
        query: PARTNER_API_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Partner API status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        partnerApiStatus?: unknown;
        partnerApiClients?: unknown;
        partnerWebhookSubscriptions?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Partner API status could not be loaded. Try again shortly.",
      };
    }

    const status = parsePartnerApiStatus(payload.data?.partnerApiStatus);
    if (
      !status ||
      !Array.isArray(payload.data?.partnerApiClients) ||
      !Array.isArray(payload.data?.partnerWebhookSubscriptions)
    ) {
      return {
        state: "unavailable",
        message: "Partner API status could not be loaded. Try again shortly.",
      };
    }

    const clients: PartnerApiClient[] = [];
    for (const raw of payload.data.partnerApiClients) {
      const parsed = parsePartnerApiClient(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Partner API status could not be loaded. Try again shortly.",
        };
      }
      clients.push(parsed);
    }

    const webhooks: PartnerWebhookSubscription[] = [];
    for (const raw of payload.data.partnerWebhookSubscriptions) {
      const parsed = parsePartnerWebhookSubscription(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Partner API status could not be loaded. Try again shortly.",
        };
      }
      webhooks.push(parsed);
    }

    return { state: "live", status, clients, webhooks };
  } catch {
    return {
      state: "unavailable",
      message: "Partner API status could not be loaded. Try again shortly.",
    };
  }
}
