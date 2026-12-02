/**
 * PAY-02 licensed gateway policy.
 * Live provider capture stays disabled. No raw card storage.
 */

export type GatewayLiveMode = "DISABLED";

export type GatewayPaymentOption = "HOSTED_CARD_CHECKOUT" | "BANK_ACCOUNT_REDIRECT";

export const GATEWAY_LIVE_MODE: GatewayLiveMode = "DISABLED";

export const COMPLIANT_PAYMENT_OPTIONS: readonly GatewayPaymentOption[] = [
  "HOSTED_CARD_CHECKOUT",
  "BANK_ACCOUNT_REDIRECT",
] as const;

export function mayCallLiveProvider(): boolean {
  return GATEWAY_LIVE_MODE !== "DISABLED";
}

export function mayCaptureLiveGatewayPayment(): boolean {
  return false;
}

export function mayStoreRawCardData(): boolean {
  return false;
}

export type GatewayStatusLike = {
  liveMode: string;
  liveCaptureAllowed: boolean;
  sandboxIntentsAllowed: boolean;
  panCvvAccepted: boolean;
  compliantPaymentOptions: string[];
};

export type GatewayGateInterpretation = {
  liveMode: GatewayLiveMode;
  liveCaptureAllowed: boolean;
  sandboxIntentsAllowed: boolean;
  panCvvAccepted: boolean;
  compliantPaymentOptions: readonly GatewayPaymentOption[];
  detail: string;
};

/**
 * Fail-closed PAY-02 capture gates for operator UI.
 * GraphQL LIVE / capture-allowed echoes still render as DISABLED / false.
 */
export function interpretGatewayStatus(
  status: GatewayStatusLike | null | undefined,
): GatewayGateInterpretation {
  if (!status) {
    return {
      liveMode: GATEWAY_LIVE_MODE,
      liveCaptureAllowed: false,
      sandboxIntentsAllowed: false,
      panCvvAccepted: false,
      compliantPaymentOptions: COMPLIANT_PAYMENT_OPTIONS,
      detail:
        "Gateway gates could not be verified — live capture stays DISABLED; PAN/CVV remain rejected.",
    };
  }

  const reported = status.liveMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    status.liveCaptureAllowed === true ||
    status.panCvvAccepted === true;

  return {
    liveMode: GATEWAY_LIVE_MODE,
    liveCaptureAllowed: false,
    sandboxIntentsAllowed: status.sandboxIntentsAllowed === true,
    panCvvAccepted: false,
    compliantPaymentOptions: COMPLIANT_PAYMENT_OPTIONS,
    detail: suspicious
      ? "GatewayLiveMode stays DISABLED — live capture and PAN/CVV remain withheld regardless of GraphQL echoes."
      : "GatewayLiveMode is DISABLED. Sandbox intents may proceed; live capture and PAN/CVV stay withheld.",
  };
}
