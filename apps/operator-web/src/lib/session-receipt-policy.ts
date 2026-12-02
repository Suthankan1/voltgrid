/**
 * PAY-05 operator session-receipt policy.
 * Licensed payment capture stays DISABLED; UNSETTLED/PENDING are never paid invoices.
 */

export type SessionReceiptLike = {
  paymentStatus: string;
  paidInvoiceClaim: boolean;
  paymentCaptureEnabled: boolean;
  currency: string;
};

export type SessionReceiptGateInterpretation = {
  paymentCaptureEnabled: boolean;
  paidInvoiceClaim: boolean;
  unsettledEstimate: boolean;
  detail: string;
};

export function mayCaptureLicensedPayment(): boolean {
  return false;
}

export function mayClaimPaidInvoice(paymentStatus: string): boolean {
  const status = paymentStatus.trim().toUpperCase();
  return status === "SETTLED";
}

/**
 * Fail-closed PAY-05 presentation gates for operator chrome.
 * GraphQL true echoes for capture / paid-invoice still render false unless
 * SETTLED — and even then this shell keeps capture DISABLED.
 */
export function interpretSessionReceiptGate(
  receipt: SessionReceiptLike | null | undefined,
): SessionReceiptGateInterpretation {
  if (!receipt) {
    return {
      paymentCaptureEnabled: false,
      paidInvoiceClaim: false,
      unsettledEstimate: false,
      detail:
        "Session receipt gates could not be verified — licensed payment capture stays DISABLED; UNSETTLED/PENDING are never paid invoices.",
    };
  }

  const status = receipt.paymentStatus.trim().toUpperCase();
  const unsettled = status === "UNSETTLED" || status === "PENDING";
  const suspicious =
    receipt.paymentCaptureEnabled === true ||
    (unsettled && receipt.paidInvoiceClaim === true) ||
    receipt.currency !== "LKR";

  return {
    paymentCaptureEnabled: false,
    paidInvoiceClaim: false,
    unsettledEstimate: unsettled,
    detail: suspicious
      ? "Receipt gates stay fail-closed — licensed payment capture stays DISABLED and UNSETTLED/PENDING never count as paid invoices regardless of GraphQL echoes."
      : unsettled
        ? "UNSETTLED/PENDING receipt is an estimate record — not a paid invoice. Licensed payment capture stays DISABLED."
        : "Session receipt presentation only. Licensed payment capture stays DISABLED in this shell.",
  };
}
