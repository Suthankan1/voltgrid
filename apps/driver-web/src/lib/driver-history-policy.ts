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
