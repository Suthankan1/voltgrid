import { getAuthHeaders, getMutationAuthHeaders } from "./auth";
import type { ComplaintCategory } from "./complaint-support-policy";

export type ComplaintSupportStatus = {
  partnerIntegrationMode: string;
  messagingMode: string;
  messagingEnabled: boolean;
  slaPolicyMode: string;
  slaVerificationStatus: string;
  slaTimersEnabled: boolean;
};

export type ComplaintSupportStatusSnapshot =
  | { state: "live"; status: ComplaintSupportStatus }
  | { state: "unavailable"; message: string };

export type ComplaintIntakeResult = {
  ticketId: string;
  referenceCode: string;
  status: string;
  slaTimersEnabled: boolean;
  messagingEnabled: boolean;
};

export type ComplaintIntakeSnapshot =
  | { state: "accepted"; result: ComplaintIntakeResult }
  | { state: "unavailable"; message: string };

export type IntakeComplaintInput = {
  organizationId?: string | null;
  idempotencyKey: string;
  category: ComplaintCategory;
  subject: string;
  details?: string | null;
  stationId?: string | null;
  transactionId?: string | null;
  receiptReference?: string | null;
  locale?: string | null;
  interruptedCharging?: boolean;
};

const STATUS_QUERY = `query ComplaintSupportStatus($organizationId: String) {
  complaintSupportStatus(organizationId: $organizationId) {
    partnerIntegrationMode
    messagingMode
    messagingEnabled
    slaPolicyMode
    slaVerificationStatus
    slaTimersEnabled
  }
}`;

const INTAKE_MUTATION = `mutation IntakeComplaint($input: IntakeComplaintInput!) {
  intakeComplaint(input: $input) {
    ticketId
    referenceCode
    status
    slaTimersEnabled
    messagingEnabled
  }
}`;

function parseStatus(value: unknown): ComplaintSupportStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const row = value as Record<string, unknown>;
  if (
    typeof row.partnerIntegrationMode !== "string" ||
    typeof row.messagingMode !== "string" ||
    typeof row.messagingEnabled !== "boolean" ||
    typeof row.slaPolicyMode !== "string" ||
    typeof row.slaVerificationStatus !== "string" ||
    typeof row.slaTimersEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    partnerIntegrationMode: row.partnerIntegrationMode,
    messagingMode: row.messagingMode,
    messagingEnabled: row.messagingEnabled,
    slaPolicyMode: row.slaPolicyMode,
    slaVerificationStatus: row.slaVerificationStatus,
    slaTimersEnabled: row.slaTimersEnabled,
  };
}

function parseResult(value: unknown): ComplaintIntakeResult | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const row = value as Record<string, unknown>;
  if (
    typeof row.ticketId !== "string" ||
    typeof row.referenceCode !== "string" ||
    typeof row.status !== "string" ||
    typeof row.slaTimersEnabled !== "boolean" ||
    typeof row.messagingEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    ticketId: row.ticketId,
    referenceCode: row.referenceCode,
    status: row.status,
    slaTimersEnabled: row.slaTimersEnabled,
    messagingEnabled: row.messagingEnabled,
  };
}

export async function getComplaintSupportStatus(
  organizationId?: string | null,
): Promise<ComplaintSupportStatusSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Operations API is not configured." };
  }
  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json", ...(await getAuthHeaders()) },
      body: JSON.stringify({
        query: STATUS_QUERY,
        variables: { organizationId: organizationId ?? null },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });
    if (!response.ok) {
      throw new Error("HTTP failure");
    }
    const payload = await response.json();
    if (payload.errors?.length) {
      throw new Error("GraphQL errors");
    }
    const status = parseStatus(payload.data?.complaintSupportStatus);
    if (!status) {
      throw new Error("Invalid response");
    }
    return { state: "live", status };
  } catch {
    return {
      state: "unavailable",
      message: "Complaint support status could not be loaded from Operations Service.",
    };
  }
}

export async function intakeComplaint(
  input: IntakeComplaintInput,
): Promise<ComplaintIntakeSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Operations API is not configured." };
  }
  const subject = input.subject.trim();
  if (!subject) {
    return { state: "unavailable", message: "Subject is required." };
  }
  if (!input.idempotencyKey.trim()) {
    return { state: "unavailable", message: "Idempotency key is required." };
  }
  try {
    const authHeaders = await getMutationAuthHeaders();
    const organizationId = authHeaders?.["X-Tenant-Id"];
    if (!authHeaders || !organizationId || (input.organizationId && input.organizationId !== organizationId)) {
      return { state: "unavailable", message: "An active session for this organization is required." };
    }
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json", ...authHeaders },
      body: JSON.stringify({
        query: INTAKE_MUTATION,
        variables: {
          input: {
            organizationId,
            idempotencyKey: input.idempotencyKey,
            category: input.category,
            subject,
            details: input.details?.trim() || null,
            stationId: input.stationId?.trim() || null,
            transactionId: input.transactionId?.trim() || null,
            receiptReference: input.receiptReference?.trim() || null,
            locale: input.locale?.trim() || null,
            interruptedCharging: Boolean(input.interruptedCharging),
            attachments: [],
          },
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) {
      throw new Error("HTTP failure");
    }
    const payload = await response.json();
    if (payload.errors?.length) {
      return { state: "unavailable", message: "Complaint intake was rejected." };
    }
    const result = parseResult(payload.data?.intakeComplaint);
    if (!result) {
      throw new Error("Invalid response");
    }
    return { state: "accepted", result };
  } catch {
    return {
      state: "unavailable",
      message: "Complaint intake could not be confirmed.",
    };
  }
}
