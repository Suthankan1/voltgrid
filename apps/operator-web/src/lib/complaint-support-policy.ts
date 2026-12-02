/**
 * Fail-closed presentation policy for ADM-03 complaint/support status.
 * Messaging stays DISABLED; SLA timers stay off while counsel verification
 * is UNVERIFIED — never invent counsel-approved deadlines in the UI.
 */

export type ComplaintSupportStatusPayload = {
  partnerIntegrationMode: string;
  messagingMode: string;
  messagingEnabled: boolean;
  slaPolicyMode: string;
  slaVerificationStatus: string;
  slaTimersEnabled: boolean;
};

export const DISABLED_COMPLAINT_SUPPORT_STATUS: ComplaintSupportStatusPayload = {
  partnerIntegrationMode: "DISABLED",
  messagingMode: "DISABLED",
  messagingEnabled: false,
  slaPolicyMode: "DISABLED",
  slaVerificationStatus: "UNVERIFIED_BY_COUNSEL",
  slaTimersEnabled: false,
};

function isBoolean(value: unknown): value is boolean {
  return typeof value === "boolean";
}

function isNonEmptyString(value: unknown): value is string {
  return typeof value === "string" && value.trim() !== "";
}

export function validComplaintSupportStatus(
  value: unknown,
): value is ComplaintSupportStatusPayload {
  if (!value || typeof value !== "object") return false;
  const row = value as Record<string, unknown>;
  return (
    isNonEmptyString(row.partnerIntegrationMode) &&
    isNonEmptyString(row.messagingMode) &&
    isBoolean(row.messagingEnabled) &&
    isNonEmptyString(row.slaPolicyMode) &&
    isNonEmptyString(row.slaVerificationStatus) &&
    isBoolean(row.slaTimersEnabled)
  );
}

export function interpretComplaintSupportStatus(
  payload: ComplaintSupportStatusPayload | null | undefined,
): {
  status: ComplaintSupportStatusPayload;
  messagingEnabled: boolean;
  slaTimersEnabled: boolean;
  detail: string;
} {
  if (!payload) {
    return {
      status: DISABLED_COMPLAINT_SUPPORT_STATUS,
      messagingEnabled: false,
      slaTimersEnabled: false,
      detail: "complaint support status missing — messaging and SLA timers withheld",
    };
  }

  const suspicious =
    payload.messagingEnabled ||
    payload.slaTimersEnabled ||
    payload.messagingMode.trim().toUpperCase() !== "DISABLED" ||
    payload.slaPolicyMode.trim().toUpperCase() !== "DISABLED" ||
    payload.partnerIntegrationMode.trim().toUpperCase() !== "DISABLED";

  return {
    status: { ...DISABLED_COMPLAINT_SUPPORT_STATUS },
    messagingEnabled: false,
    slaTimersEnabled: false,
    detail: suspicious
      ? "refusing messaging/SLA enablement claims while counsel verification stays UNVERIFIED and gates stay DISABLED"
      : "Messaging DISABLED; SLA timers off (UNVERIFIED_BY_COUNSEL); partner bridge DISABLED",
  };
}
