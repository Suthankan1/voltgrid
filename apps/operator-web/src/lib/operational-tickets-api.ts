import { getAuthHeaders } from "./auth";
import { isTicketCursor } from "./ticket-pagination";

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
      nextCursor: string | null;
      limited: boolean;
    }
  | {
      state: "unavailable";
      message: string;
    };

const PARTNER_MODE = `
  operationalTicketPartnerMode(organizationId: $organizationId) {
    partnerIntegrationMode partnerBridgeEnabled observabilityAutoIntakeEnabled
  }
`;
const TICKET_FIELDS = `
  id organizationId referenceCode source severity status stationId transactionId
  connectorKey subject details ownerSubjectId assigneeSubjectId version createdAt
  updatedAt resolvedAt closedAt partnerIntegrationMode
`;

const TICKETS_TRIAGE_QUERY = `
  query OperatorOperationalTicketsTriage($organizationId: String!, $after: String) {
    ${PARTNER_MODE}
    operationalTicketConnection(organizationId: $organizationId, first: 20, after: $after) {
      nodes { ${TICKET_FIELDS} }
      pageInfo { hasNextPage endCursor }
    }
  }
`;

const LEGACY_TICKETS_QUERY = `
  query OperatorOperationalTicketsLegacy($organizationId: String!) {
    ${PARTNER_MODE}
    operationalTickets(organizationId: $organizationId) { ${TICKET_FIELDS} }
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

type TicketQueryResult = {
  errors?: { message?: string; extensions?: { code?: string } }[];
  data?: {
    operationalTicketPartnerMode?: unknown;
    operationalTickets?: unknown;
    operationalTicketConnection?: {
      nodes?: unknown;
      pageInfo?: { hasNextPage?: unknown; endCursor?: unknown };
    };
  };
};

function unavailable(
  message = "Operational tickets could not be loaded. Try again shortly.",
): OperationalTicketsSnapshot {
  return { state: "unavailable", message };
}

async function requestTickets(
  endpoint: string,
  headers: HeadersInit,
  query: string,
  variables: Record<string, string | null>,
): Promise<TicketQueryResult> {
  const response = await fetch(endpoint, {
    method: "POST",
    headers,
    body: JSON.stringify({ query, variables }),
    cache: "no-store",
    signal: AbortSignal.timeout(5000),
  });
  if (!response.ok) throw new Error("Ticket query unavailable");
  return response.json();
}

export async function getOperationalTicketsSnapshot(
  organizationId: string | null,
  after?: string | string[],
): Promise<OperationalTicketsSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) return unavailable("Operations API is not configured.");
  if (!organizationId) return unavailable("Select an organization to view its tickets.");

  const invalidPage = "This ticket page link is no longer valid. Return to the first page.";
  if (after !== undefined && !isTicketCursor(after)) return unavailable(invalidPage);

  try {
    const headers = { "Content-Type": "application/json", ...(await getAuthHeaders()) };
    let payload = await requestTickets(endpoint, headers, TICKETS_TRIAGE_QUERY, {
      organizationId, after: after ?? null,
    });
    let limited = false;
    if (payload.errors?.length) {
      if (payload.errors.every(error => error.extensions?.code === "TICKET_CURSOR_UNCONFIGURED")) {
        if (after) {
          return unavailable("Ticket pagination is unavailable. Return to the first page to see recent tickets.");
        }
        payload = await requestTickets(endpoint, headers, LEGACY_TICKETS_QUERY, { organizationId });
        limited = true;
      } else if (after && payload.errors.every(error =>
        error.extensions?.code === "BAD_REQUEST" && error.message === "Invalid operational ticket cursor"
      )) {
        return unavailable(invalidPage);
      } else {
        return unavailable();
      }
    }

    if (payload.errors?.length) return unavailable();
    const partnerMode = parseOperationalTicketPartnerMode(payload.data?.operationalTicketPartnerMode);
    const connection = payload.data?.operationalTicketConnection;
    const rows = limited ? payload.data?.operationalTickets : connection?.nodes;
    if (!partnerMode || !Array.isArray(rows) || rows.length > (limited ? 50 : 20)) return unavailable();

    let nextCursor: string | null = null;
    if (!limited) {
      const pageInfo = connection?.pageInfo;
      if (typeof pageInfo?.hasNextPage !== "boolean") return unavailable();
      if (rows.length === 0) {
        if (pageInfo.hasNextPage || pageInfo.endCursor !== null) return unavailable();
      } else {
        if (!isTicketCursor(pageInfo.endCursor) || pageInfo.endCursor === after) return unavailable();
        if (pageInfo.hasNextPage) nextCursor = pageInfo.endCursor;
      }
    }

    const tickets: OperationalTicket[] = [];
    for (const raw of rows) {
      const ticket = parseOperationalTicket(raw);
      if (!ticket || ticket.organizationId !== organizationId) return unavailable();
      tickets.push(ticket);
    }
    return { state: "live", partnerMode, tickets, nextCursor, limited };
  } catch {
    return unavailable();
  }
}
