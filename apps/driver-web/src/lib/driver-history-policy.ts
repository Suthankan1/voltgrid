import { DriverFeatureGates } from "./driver-feature-gates";

export const DriverHistoryExportMode = {
  DISABLED: "DISABLED",
} as const;

export function currentHistoryExportMode(): string {
  return DriverHistoryExportMode.DISABLED;
}

export function mayExportHistory(): boolean {
  return currentHistoryExportMode() !== DriverHistoryExportMode.DISABLED;
}

/** History UI must not claim paid invoice for UNSETTLED receipts. */
export function mayClaimPaidInvoice(paymentStatus: string | null | undefined): boolean {
  if (!DriverFeatureGates.licensedPaymentCapture) {
    return false;
  }
  return paymentStatus === "SETTLED";
}

export function historySupportReference(input: {
  missingReceipt: boolean;
  receiptNumber?: string | null;
  stationId: string;
  transactionId: string;
}): string {
  if (!input.missingReceipt && input.receiptNumber) {
    return input.receiptNumber;
  }
  return `${input.stationId}:${input.transactionId}`;
}

export type DriverHistoryPageLike = {
  exportMode?: string | null;
  content?: Array<{
    receipt?: {
      missingReceipt?: boolean;
      paymentStatus?: string | null;
      paidInvoiceClaim?: boolean;
    } | null;
  }> | null;
};

/**
 * Fail-closed interpreter for DRV-06 GraphQL history pages.
 * Suspicious ENABLED export or paid-invoice claims stay locked while gates are off.
 */
export function interpretDriverHistoryPage(page: DriverHistoryPageLike | null | undefined): {
  mayExport: boolean;
  mayClaimAnyPaidInvoice: boolean;
  detail: string;
} {
  if (!page) {
    return {
      mayExport: false,
      mayClaimAnyPaidInvoice: false,
      detail: "history page missing",
    };
  }

  const exportMode = (page.exportMode ?? "").toUpperCase();
  const suspiciousExport =
    exportMode.includes("ENABLED") ||
    exportMode.includes("ALLOWED") ||
    (exportMode !== "" && exportMode !== DriverHistoryExportMode.DISABLED);

  let paidClaim = false;
  for (const item of page.content ?? []) {
    const receipt = item?.receipt;
    if (!receipt) continue;
    if (receipt.paidInvoiceClaim === true || mayClaimPaidInvoice(receipt.paymentStatus)) {
      paidClaim = true;
    }
  }

  return {
    mayExport: false,
    mayClaimAnyPaidInvoice: false,
    detail: suspiciousExport || paidClaim
      ? "refusing suspicious export/paid-invoice claims while gates stay DISABLED"
      : "history export DISABLED; ownership-scoped read only",
  };
}
