"use server";

import { getAuthHeaders } from "./auth";
import {
  downloadSessionReceiptJson,
  downloadSessionReceiptText,
} from "./session-receipt-api";

export type SessionReceiptDownloadActionResult =
  | {
      ok: true;
      fileName: string;
      mimeType: "application/json" | "text/plain";
      body: string;
      label: "session-receipt" | "unsettled-estimate-record";
      paidInvoiceClaim: false;
      paymentCaptureEnabled: false;
    }
  | { ok: false; message: string };

/**
 * Authenticated PAY-05 receipt download for the history UX.
 * UNSETTLED/PENDING stay estimate records — not a paid invoice.
 */
export async function downloadSessionReceiptAction(input: {
  organizationId: string;
  receiptId: string;
  format: "json" | "text";
}): Promise<SessionReceiptDownloadActionResult> {
  const authHeaders = await getAuthHeaders();
  const organizationId = authHeaders["X-Tenant-Id"];
  if (!organizationId || input.organizationId !== organizationId) {
    return { ok: false, message: "An active session for this organization is required." };
  }
  const receiptId = input.receiptId.trim();
  if (!receiptId) {
    return { ok: false, message: "receiptId is required" };
  }

  const result =
    input.format === "text"
      ? await downloadSessionReceiptText(organizationId, receiptId, authHeaders)
      : await downloadSessionReceiptJson(organizationId, receiptId, authHeaders);

  if (result.state !== "ready") {
    return { ok: false, message: result.detail };
  }

  return {
    ok: true,
    fileName: result.artifact.fileName,
    mimeType: result.artifact.mimeType,
    body: result.artifact.body,
    label: result.artifact.label,
    paidInvoiceClaim: false,
    paymentCaptureEnabled: false,
  };
}
