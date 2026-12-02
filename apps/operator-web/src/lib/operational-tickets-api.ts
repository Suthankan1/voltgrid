import { getAuthHeaders } from "./auth";

export type OperationalTicketSource =
  | "CUSTOMER_COMPLAINT"
  | "OPERATOR_REPORT"
  | "OBSERVABILITY_ALERT";

export type OperationalTicketSeverity = "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";

export type OperationalTicketStatus = "OPEN" | "ASSIGNED" | "RESOLVED" | "CLOSED";

export type OperationalTicket = {
  id: string;
  organizationId: string;
  referenceCode: string;
  source: OperationalTicketSource;
  severity: OperationalTicketSeverity;
  status: OperationalTicketStatus;
  stationId: string | null;
  transactionId: string | null;
  connectorKey: string | null;
  subject: string;
  details: string | null;
  ownerSubjectId: string;
  assigneeSubjectId: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
  closedAt: string | null;
  partnerIntegrationMode: string;
};

export type OperationalTicketPartnerMode = {
  partnerIntegrationMode: string;
  partnerBridgeEnabled: boolean;
  observabilityAutoIntakeEnabled: boolean;
};

export type OperationalTicketsSnapshot =
  | {
      state: "live";
      partnerMode: OperationalTicketPartnerMode;
      tickets: OperationalTicket[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const TICKETS_TRIAGE_QUERY = `
  query OperatorOperationalTicketsTriage($organizationId: String) {
    operationalTicketPartnerMode(organizationId: $organizationId) {
      partnerIntegrationMode
      partnerBridgeEnabled
      observabilityAutoIntakeEnabled
    }
    operationalTickets(organizationId: $organizationId) {
      id
      organizationId
      referenceCode
      source
      severity
      status
      stationId
      transactionId
      connectorKey
      subject
      details
      ownerSubjectId
      assigneeSubjectId
      version
      createdAt
      updatedAt
      resolvedAt
      closedAt
      partnerIntegrationMode
    }
  }
`;

const SOURCES = new Set<OperationalTicketSource>([
  "CUSTOMER_COMPLAINT",
  "OPERATOR_REPORT",
  "OBSERVABILITY_ALERT",
]);

const SEVERITIES = new Set<OperationalTicketSeverity>([
  "LOW",
  "MEDIUM",
  "HIGH",
  "CRITICAL",
]);

const STATUSES = new Set<OperationalTicketStatus>([
  "OPEN",
  "ASSIGNED",
  "RESOLVED",
  "CLOSED",
]);

export function parseOperationalTicketPartnerMode(
  value: unknown,
): OperationalTicketPartnerMode | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.partnerIntegrationMode !== "string" ||
    typeof node.partnerBridgeEnabled !== "boolean" ||
    typeof node.observabilityAutoIntakeEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    partnerIntegrationMode: node.partnerIntegrationMode,
    partnerBridgeEnabled: node.partnerBridgeEnabled,
    observabilityAutoIntakeEnabled: node.observabilityAutoIntakeEnabled,
  };
}

export function parseOperationalTicket(value: unknown): OperationalTicket | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.referenceCode !== "string" ||
    typeof node.source !== "string" ||
    !SOURCES.has(node.source as OperationalTicketSource) ||
    typeof node.severity !== "string" ||
    !SEVERITIES.has(node.severity as OperationalTicketSeverity) ||
    typeof node.status !== "string" ||
    !STATUSES.has(node.status as OperationalTicketStatus) ||
    typeof node.subject !== "string" ||
    typeof node.ownerSubjectId !== "string" ||
    typeof node.version !== "number" ||
    !Number.isInteger(node.version) ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    typeof node.partnerIntegrationMode !== "string"
  ) {
    return null;
  }
  if (
    !(node.stationId === null || typeof node.stationId === "string") ||
    !(node.transactionId === null || typeof node.transactionId === "string") ||
    !(node.connectorKey === null || typeof node.connectorKey === "string") ||
    !(node.details === null || typeof node.details === "string") ||
    !(node.assigneeSubjectId === null || typeof node.assigneeSubjectId === "string") ||
    !(node.resolvedAt === null || typeof node.resolvedAt === "string") ||
    !(node.closedAt === null || typeof node.closedAt === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    referenceCode: node.referenceCode,
    source: node.source as OperationalTicketSource,
    severity: node.severity as OperationalTicketSeverity,
    status: node.status as OperationalTicketStatus,
    stationId: node.stationId,
    transactionId: node.transactionId,
    connectorKey: node.connectorKey,
    subject: node.subject,
    details: node.details,
    ownerSubjectId: node.ownerSubjectId,
    assigneeSubjectId: node.assigneeSubjectId,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
    resolvedAt: node.resolvedAt,
    closedAt: node.closedAt,
    partnerIntegrationMode: node.partnerIntegrationMode,
  };
}

/**
 * Loads OPS-02 triage queue + partner gate from Operations Service.
 * Malformed payloads and transport failures stay unavailable (no invented tickets).
 */
export async function getOperationalTicketsSnapshot(
  organizationId?: string | null,
): Promise<OperationalTicketsSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Operations API is not configured.",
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
        query: TICKETS_TRIAGE_QUERY,
        variables: { organizationId: organizationId ?? null },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Operational tickets could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        operationalTicketPartnerMode?: unknown;
        operationalTickets?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Operational tickets could not be loaded. Try again shortly.",
      };
    }

    const partnerMode = parseOperationalTicketPartnerMode(
      payload.data?.operationalTicketPartnerMode,
    );
    if (!partnerMode || !Array.isArray(payload.data?.operationalTickets)) {
      return {
        state: "unavailable",
        message: "Operational tickets could not be loaded. Try again shortly.",
      };
    }

    const tickets: OperationalTicket[] = [];
    for (const raw of payload.data.operationalTickets) {
      const parsed = parseOperationalTicket(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Operational tickets could not be loaded. Try again shortly.",
        };
      }
      tickets.push(parsed);
    }

    return { state: "live", partnerMode, tickets };
  } catch {
    return {
      state: "unavailable",
      message: "Operational tickets could not be loaded. Try again shortly.",
    };
  }
}
