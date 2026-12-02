/**
 * PAY-01 versioned tariff policy.
 * Licensed payment capture stays disabled; CommercialActivationGate unwired.
 */

export type TariffPaymentCaptureMode = "DISABLED";

export const TARIFF_PAYMENT_CAPTURE_MODE: TariffPaymentCaptureMode = "DISABLED";

export function mayEnablePaymentCapture(): boolean {
  return TARIFF_PAYMENT_CAPTURE_MODE !== "DISABLED";
}

export function mayMutatePublishedTariffComponents(): boolean {
  return false;
}

export type TariffVersionLike = {
  id: string;
  organizationId: string;
  siteId: string | null;
  stationId: string | null;
  evseId: number | null;
  scope: string;
  version: number;
  currency: string;
  timezone: string;
  roundingPolicy: string;
  effectiveFrom: string;
  effectiveTo: string | null;
  status: string;
  components: Array<{ type: string; unitPriceLkr: number; taxBps: number | null }>;
};

export type TariffGateInterpretation = {
  paymentCaptureMode: TariffPaymentCaptureMode;
  paymentCaptureEnabled: boolean;
  componentMutationAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed PAY-01 payment-capture gates for operator UI.
 */
export function interpretTariffGates(): TariffGateInterpretation {
  return {
    paymentCaptureMode: TARIFF_PAYMENT_CAPTURE_MODE,
    paymentCaptureEnabled: false,
    componentMutationAllowed: false,
    detail:
      "Tariff payment capture stays DISABLED. Published versions are immutable; CommercialActivationGate stays unwired.",
  };
}

export function paymentCaptureHonest(claim: boolean | undefined): boolean {
  return mayEnablePaymentCapture() && claim === true;
}
