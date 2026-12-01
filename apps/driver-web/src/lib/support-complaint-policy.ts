/**
 * ADM-03 driver support/complaint policy mirrors.
 * SLA timers and paid messaging stay off until counsel/provider approval.
 */
export const ComplaintSlaPolicyMode = {
  DISABLED: "DISABLED",
} as const;

export const ComplaintMessagingMode = {
  DISABLED: "DISABLED",
} as const;

export const COMPLAINT_ATTACHMENT_MAX = 3;
export const COMPLAINT_ATTACHMENT_MAX_BYTES = 5 * 1024 * 1024;

export function mayDisplayComplaintSlaTimers(): boolean {
  return ComplaintSlaPolicyMode.DISABLED !== "DISABLED";
}

export function maySendComplaintMessages(): boolean {
  return ComplaintMessagingMode.DISABLED !== "DISABLED";
}

export function isAttachmentAllowed(input: {
  fileName: string;
  contentType: string;
  sizeBytes: number;
}): boolean {
  const name = (input.fileName || "").trim().toLowerCase();
  if (!name || name.includes("..") || name.endsWith(".exe") || name.endsWith(".sh")) {
    return false;
  }
  if (input.sizeBytes <= 0 || input.sizeBytes > COMPLAINT_ATTACHMENT_MAX_BYTES) {
    return false;
  }
  const allowed = new Set(["image/jpeg", "image/png", "application/pdf", "text/plain"]);
  return allowed.has((input.contentType || "").trim().toLowerCase());
}

export function buildComplaintDraft(input: {
  supportReference?: string | null;
  stationId?: string | null;
  transactionId?: string | null;
}): { subjectHint: string; contextReference: string } {
  const context =
    input.supportReference ||
    (input.stationId && input.transactionId
      ? `${input.stationId}:${input.transactionId}`
      : "unlinked");
  return {
    subjectHint: "complaint.fileComplaint",
    contextReference: context,
  };
}
