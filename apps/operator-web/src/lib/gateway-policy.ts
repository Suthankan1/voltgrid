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
