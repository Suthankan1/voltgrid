/**
 * ADM-03 operator complaint/support policy mirrors.
 * SLA timers and paid messaging stay DISABLED until counsel/provider approval.
 * Partner / OCPI stay DISABLED.
 */
export const ComplaintSlaPolicyMode = {
  DISABLED: "DISABLED",
} as const;

export const ComplaintMessagingMode = {
  DISABLED: "DISABLED",
} as const;

export const PartnerIntegrationMode = {
  DISABLED: "DISABLED",
} as const;

export const ComplaintSlaVerificationStatus = {
  UNVERIFIED_BY_COUNSEL: "UNVERIFIED_BY_COUNSEL",
} as const;

export type ComplaintCategory = "SESSION" | "BILLING" | "HARDWARE" | "OTHER";

export const COMPLAINT_CATEGORIES: readonly ComplaintCategory[] = [
  "SESSION",
  "BILLING",
  "HARDWARE",
  "OTHER",
] as const;

export function mayDisplayComplaintSlaTimers(status?: {
  slaTimersEnabled?: boolean;
  slaPolicyMode?: string;
}): boolean {
  if (ComplaintSlaPolicyMode.DISABLED === "DISABLED") {
    return false;
  }
  return status?.slaTimersEnabled === true && status?.slaPolicyMode !== "DISABLED";
}

export function maySendComplaintMessages(status?: {
  messagingEnabled?: boolean;
  messagingMode?: string;
}): boolean {
  if (ComplaintMessagingMode.DISABLED === "DISABLED") {
    return false;
  }
  return status?.messagingEnabled === true && status?.messagingMode !== "DISABLED";
}

export function interpretComplaintSupportStatus(status: {
  partnerIntegrationMode: string;
  messagingMode: string;
  messagingEnabled: boolean;
  slaPolicyMode: string;
  slaVerificationStatus: string;
  slaTimersEnabled: boolean;
}): {
  partnerDisabled: boolean;
  messagingDisabled: boolean;
  slaTimersDisabled: boolean;
  counselUnverified: boolean;
} {
  return {
    partnerDisabled: status.partnerIntegrationMode === PartnerIntegrationMode.DISABLED,
    messagingDisabled:
      status.messagingMode === ComplaintMessagingMode.DISABLED || !status.messagingEnabled,
    slaTimersDisabled:
      status.slaPolicyMode === ComplaintSlaPolicyMode.DISABLED || !status.slaTimersEnabled,
    counselUnverified:
      status.slaVerificationStatus === ComplaintSlaVerificationStatus.UNVERIFIED_BY_COUNSEL,
  };
}
