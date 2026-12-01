/**
 * PAY-04 wallet/credits policy.
 * Live top-up/capture/payout stays disabled.
 */

export type WalletLiveMode = "DISABLED";

export const WALLET_LIVE_MODE: WalletLiveMode = "DISABLED";

export function mayPayoutOrTopUpLive(): boolean {
  return WALLET_LIVE_MODE !== "DISABLED";
}

export function mayCaptureLive(): boolean {
  return false;
}

export function canHold(availableLkr: number, holdLkr: number): boolean {
  return holdLkr > 0 && availableLkr >= holdLkr;
}
