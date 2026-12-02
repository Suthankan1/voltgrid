import type { WalletSnapshot } from "./wallet-api";
import {
  WALLET_LIVE_MODE,
  accountDisplayFlags,
  interpretWalletStatus,
} from "./wallet-policy";

export type WalletAvailability = "live" | "unavailable";

export type WalletAccountPresentation = {
  id: string;
  ownerSubjectId: string;
  availableBalanceLkr: string;
  heldBalanceLkr: string;
  status: string;
  note: string;
  liveMoneyMovementAuthorized: boolean;
  liveTopUpClaimed: boolean;
  livePayoutClaimed: boolean;
  updatedAt: string;
};

export type WalletPresentationModel = {
  availability: WalletAvailability;
  errorMessage: string | null;
  gateDetail: string;
  liveMode: typeof WALLET_LIVE_MODE;
  liveMoneyMovementAllowed: boolean;
  sandboxLedgerAllowed: boolean;
  ownerSubjectId: string | null;
  account: WalletAccountPresentation | null;
};

/**
 * Builds PAY-04 presentation without enabling live money movement.
 */
export function buildWalletModel(snapshot: WalletSnapshot): WalletPresentationModel {
  const gate = interpretWalletStatus(null);
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gateDetail: snapshot.gateDetail,
      liveMode: WALLET_LIVE_MODE,
      liveMoneyMovementAllowed: false,
      sandboxLedgerAllowed: gate.sandboxLedgerAllowed,
      ownerSubjectId: snapshot.ownerSubjectId,
      account: null,
    };
  }

  const account =
    snapshot.account == null
      ? null
      : (() => {
          const flags = accountDisplayFlags(snapshot.account);
          return {
            id: snapshot.account.id,
            ownerSubjectId: snapshot.account.ownerSubjectId,
            availableBalanceLkr: snapshot.account.availableBalanceLkr,
            heldBalanceLkr: snapshot.account.heldBalanceLkr,
            status: snapshot.account.status,
            note: snapshot.account.note,
            liveMoneyMovementAuthorized: flags.liveMoneyMovementAuthorized,
            liveTopUpClaimed: flags.liveTopUpClaimed,
            livePayoutClaimed: flags.livePayoutClaimed,
            updatedAt: snapshot.account.updatedAt,
          };
        })();

  return {
    availability: "live",
    errorMessage: null,
    gateDetail: snapshot.gateDetail,
    liveMode: WALLET_LIVE_MODE,
    liveMoneyMovementAllowed: false,
    sandboxLedgerAllowed: true,
    ownerSubjectId: snapshot.ownerSubjectId,
    account,
  };
}
