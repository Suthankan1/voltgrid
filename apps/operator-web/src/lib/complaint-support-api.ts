import { getAuthHeaders } from "./auth";
import {
  DISABLED_COMPLAINT_SUPPORT_STATUS,
  interpretComplaintSupportStatus,
  validComplaintSupportStatus,
  type ComplaintSupportStatusPayload,
} from "./complaint-support-policy";

export type { ComplaintSupportStatusPayload } from "./complaint-support-policy";
export {
  DISABLED_COMPLAINT_SUPPORT_STATUS,
  interpretComplaintSupportStatus,
  validComplaintSupportStatus,
} from "./complaint-support-policy";

const STATUS_QUERY = `
  query OperatorComplaintSupportStatus($organizationId: String) {
    complaintSupportStatus(organizationId: $organizationId) {
      partnerIntegrationMode
      messagingMode
      messagingEnabled
      slaPolicyMode
      slaVerificationStatus
      slaTimersEnabled
    }
  }
`;

export type ComplaintSupportSnapshot =
  | {
      state: "live";
      organizationId: string;
      status: ComplaintSupportStatusPayload;
      detail: string;
    }
  | {
      state: "unavailable" | "missing";
      organizationId: string;
      status: ComplaintSupportStatusPayload;
      detail: string;
      message: string;
    };

export async function getComplaintSupportSnapshot(
  organizationId: string | null | undefined,
): Promise<ComplaintSupportSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const withheld = interpretComplaintSupportStatus(null);

  if (!org) {
    return {
      state: "missing",
      organizationId: "",
      status: withheld.status,
      detail: withheld.detail,
      message: "Organization context is required to load complaint support status.",
    };
  }

  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      organizationId: org,
      status: withheld.status,
      detail: withheld.detail,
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
        query: STATUS_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        organizationId: org,
        status: withheld.status,
        detail: withheld.detail,
        message: `Operations API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: { complaintSupportStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    const raw = payload.data?.complaintSupportStatus;
    if (!validComplaintSupportStatus(raw) || payload.errors?.length) {
      return {
        state: "unavailable",
        organizationId: org,
        status: withheld.status,
        detail: withheld.detail,
        message: "Complaint support status could not be loaded.",
      };
    }

    const interpreted = interpretComplaintSupportStatus(raw);
    return {
      state: "live",
      organizationId: org,
      status: interpreted.status,
      detail: interpreted.detail,
    };
  } catch {
    return {
      state: "unavailable",
      organizationId: org,
      status: withheld.status,
      detail: withheld.detail,
      message: "Operations API could not be reached for complaint support status.",
    };
  }
}
