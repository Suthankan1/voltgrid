import { DriverFeatureGates } from "./driver-feature-gates";
import { mayClaimPaidInvoice } from "./driver-history-policy";

/** PAY-05 presentation of an immutable session receipt for download (not a live invoice claim). */
export type SessionReceiptDownloadSource = {
  id: string;
  organizationId: string;
  receiptNumber: string;
  receiptSequence: number;
  stationId: string;
  transactionId: string;
  siteId?: string | null;
  evseId?: number | null;
  quoteId?: string | null;
  tariffVersionId: string;
  currency: string;
  timezone: string;
  lifecycleStatus: string;
  paymentStatus: string;
  paymentIntentId?: string | null;
  billOutcome: string;
  reviewReason?: string | null;
  subtotalLkr: number;
  taxTotalLkr: number;
  totalLkr: number;
  energyKwh?: number | null;
  durationMinutes?: number | null;
  idleMinutes?: number | null;
  meterQuality: string;
  issuedAt?: string | null;
  createdAt: string;
  createdBy: string;
  paidInvoiceClaim: boolean;
  paymentCaptureEnabled: boolean;
};

export type SessionReceiptDownloadArtifact = {
  fileName: string;
  mimeType: "application/json" | "text/plain";
  body: string;
  label: "session-receipt" | "unsettled-estimate-record";
  paidInvoiceClaim: false;
  paymentCaptureEnabled: false;
};

function assertSafeReceipt(source: SessionReceiptDownloadSource): void {
  if (source.currency !== "LKR") {
    throw new Error("Receipt download requires LKR currency");
  }
  if (source.paymentCaptureEnabled === true) {
    throw new Error("Refusing receipt download while paymentCaptureEnabled is true");
  }
  // This shell never advertises paid invoices — licensed capture stays DISABLED.
  if (
    source.paidInvoiceClaim === true ||
    mayClaimPaidInvoice(source.paymentStatus) ||
    DriverFeatureGates.licensedPaymentCapture
  ) {
    throw new Error("Refusing paid-invoice claim while licensed payment capture stays DISABLED");
  }
}

/**
 * Build a downloadable JSON artifact for an authenticated session receipt.
 * UNSETTLED / PENDING are labeled estimate records — never paid invoices.
 */
export function formatSessionReceiptDownloadJson(
  source: SessionReceiptDownloadSource,
): SessionReceiptDownloadArtifact {
  assertSafeReceipt(source);
  const unsettled =
    source.paymentStatus === "UNSETTLED" || source.paymentStatus === "PENDING";
  const payload = {
    kind: unsettled ? "voltgrid.session_receipt.unsettled" : "voltgrid.session_receipt",
    disclaimer: unsettled
      ? "UNSETTLED/PENDING receipt — not a paid invoice; payment capture DISABLED"
      : "Session receipt presentation; licensed payment capture remains DISABLED in this shell",
    paidInvoiceClaim: false,
    paymentCaptureEnabled: false,
    receipt: {
      id: source.id,
      organizationId: source.organizationId,
      receiptNumber: source.receiptNumber,
      receiptSequence: source.receiptSequence,
      stationId: source.stationId,
      transactionId: source.transactionId,
      siteId: source.siteId ?? null,
      evseId: source.evseId ?? null,
      quoteId: source.quoteId ?? null,
      tariffVersionId: source.tariffVersionId,
      currency: source.currency,
      timezone: source.timezone,
      lifecycleStatus: source.lifecycleStatus,
      paymentStatus: source.paymentStatus,
      paymentIntentId: source.paymentIntentId ?? null,
      billOutcome: source.billOutcome,
      reviewReason: source.reviewReason ?? null,
      subtotalLkr: source.subtotalLkr,
      taxTotalLkr: source.taxTotalLkr,
      totalLkr: source.totalLkr,
      energyKwh: source.energyKwh ?? null,
      durationMinutes: source.durationMinutes ?? null,
      idleMinutes: source.idleMinutes ?? null,
      meterQuality: source.meterQuality,
      issuedAt: source.issuedAt ?? null,
      createdAt: source.createdAt,
      createdBy: source.createdBy,
    },
  };
  return {
    fileName: `${source.receiptNumber.replace(/[^A-Za-z0-9._-]+/g, "_")}.json`,
    mimeType: "application/json",
    body: `${JSON.stringify(payload, null, 2)}\n`,
    label: unsettled ? "unsettled-estimate-record" : "session-receipt",
    paidInvoiceClaim: false,
    paymentCaptureEnabled: false,
  };
}

/** Human-readable plain-text twin of {@link formatSessionReceiptDownloadJson}. */
export function formatSessionReceiptDownloadText(
  source: SessionReceiptDownloadSource,
): SessionReceiptDownloadArtifact {
  const json = formatSessionReceiptDownloadJson(source);
  const lines = [
    "VoltGrid session receipt",
    `Receipt: ${source.receiptNumber}`,
    `Status: ${source.paymentStatus} / ${source.lifecycleStatus}`,
    `Station: ${source.stationId}`,
    `Transaction: ${source.transactionId}`,
    `Tariff version: ${source.tariffVersionId}`,
    `Currency: ${source.currency}`,
    `Subtotal LKR: ${source.subtotalLkr}`,
    `Tax LKR: ${source.taxTotalLkr}`,
    `Total LKR: ${source.totalLkr}`,
    `Meter quality: ${source.meterQuality}`,
    `Created: ${source.createdAt}`,
    "",
    json.label === "unsettled-estimate-record"
      ? "NOTE: UNSETTLED/PENDING — not a paid invoice. Payment capture DISABLED."
      : "NOTE: Licensed payment capture remains DISABLED in this shell. Not a commercial paid-invoice export.",
    "",
  ];
  return {
    fileName: `${source.receiptNumber.replace(/[^A-Za-z0-9._-]+/g, "_")}.txt`,
    mimeType: "text/plain",
    body: lines.join("\n"),
    label: json.label,
    paidInvoiceClaim: false,
    paymentCaptureEnabled: false,
  };
}
