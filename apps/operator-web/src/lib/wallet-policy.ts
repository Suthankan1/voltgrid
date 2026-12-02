/**
 * PAY-04 wallet/credits policy.
 * Live top-up/capture/payout stays disabled.
 */

export type WalletLiveMode = "DISABLED";

export const WALLET_LIVE_MODE: WalletLiveMode = "DISABLED";

export type WalletStatusLike = {
  liveMode: string;
  liveMoneyMovementAllowed: boolean;
  sandboxLedgerAllowed: boolean;
};

export type WalletAccountLike = {
  id: string;
  organizationId: string;
  ownerSubjectId: string;
  availableBalanceLkr: string;
  heldBalanceLkr: string;
  status: string;
  liveMoneyMovementAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export function mayPayoutOrTopUpLive(): boolean {
  return WALLET_LIVE_MODE !== "DISABLED";
}

export function mayCaptureLive(): boolean {
  return false;
}

export function canHold(availableLkr: number, holdLkr: number): boolean {
  return holdLkr > 0 && availableLkr >= holdLkr;
}

export function interpretWalletStatus(
  _status?: WalletStatusLike | null,
): {
  liveMode: typeof WALLET_LIVE_MODE;
  liveMoneyMovementAllowed: boolean;
  sandboxLedgerAllowed: boolean;
  detail: string;
} {
  return {
    liveMode: WALLET_LIVE_MODE,
    liveMoneyMovementAllowed: false,
    sandboxLedgerAllowed: true,
    detail:
      "WalletLiveMode DISABLED. Live top-up/capture/payout stay off; sandbox ledger reads remain informational only.",
  };
}

export function accountDisplayFlags(account: WalletAccountLike): {
  liveMoneyMovementAuthorized: boolean;
  liveTopUpClaimed: boolean;
  livePayoutClaimed: boolean;
} {
  return {
    liveMoneyMovementAuthorized: false,
    liveTopUpClaimed: mayPayoutOrTopUpLive() && account.liveMoneyMovementAuthorized,
    livePayoutClaimed: mayPayoutOrTopUpLive() && account.liveMoneyMovementAuthorized,
  };
}
