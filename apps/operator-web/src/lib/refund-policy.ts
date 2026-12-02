/**
 * PAY-06 refund / reconciliation policy.
 * Provider payout / funds transfer stays disabled.
 */

export type RefundProviderPayoutMode = "DISABLED";

export const REFUND_PROVIDER_PAYOUT_MODE: RefundProviderPayoutMode = "DISABLED";

export function mayTransferProviderFunds(): boolean {
  return REFUND_PROVIDER_PAYOUT_MODE !== "DISABLED";
}

export function mayEnableProviderPayout(): boolean {
  return false;
}

export type RefundProviderStatusLike = {
  providerPayoutStatus: string;
  providerPayoutEnabled: boolean;
};

export type RefundRequestLike = {
  id: string;
  organizationId: string;
  receiptId: string;
  stationId: string;
  transactionId: string;
  amountLkr: number;
  currency: string;
  status: string;
  reasonCode: string;
  providerPayoutStatus: string;
  ledgerGroupId: string | null;
  createdAt: string;
  createdBy: string;
  fundsTransferred: boolean;
};

export type RefundGateInterpretation = {
  providerPayoutStatus: RefundProviderPayoutMode;
  providerPayoutEnabled: boolean;
  fundsTransferAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed PAY-06 payout gates for operator UI.
 * GraphQL ENABLED / payout echoes still render as DISABLED / false.
 */
export function interpretRefundProviderStatus(
  status: RefundProviderStatusLike | null | undefined,
): RefundGateInterpretation {
  if (!status) {
    return {
      providerPayoutStatus: REFUND_PROVIDER_PAYOUT_MODE,
      providerPayoutEnabled: false,
      fundsTransferAllowed: false,
      detail:
        "Refund payout gates could not be verified — provider payout and funds transfer stay DISABLED.",
    };
  }

  const reported = status.providerPayoutStatus.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.providerPayoutEnabled === true;

  return {
    providerPayoutStatus: REFUND_PROVIDER_PAYOUT_MODE,
    providerPayoutEnabled: false,
    fundsTransferAllowed: false,
    detail: suspicious
      ? "Provider payout stays DISABLED — funds transfer remains withheld regardless of GraphQL echoes."
      : "Provider payout is DISABLED. Local APPROVED_LOCAL refunds may exist; fundsTransferred stays false.",
  };
}

export function normalizeRefundRequest(row: RefundRequestLike): RefundRequestLike {
  return {
    ...row,
    providerPayoutStatus: REFUND_PROVIDER_PAYOUT_MODE,
    fundsTransferred: mayTransferProviderFunds() && row.fundsTransferred,
  };
}
