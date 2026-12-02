/**
 * AUTH-02 offline idToken / local-list operator policy mirror.
 * OfflineLocalListMode stays DISABLED — no SendLocalList or offline RFID claim.
 */
export const OfflineLocalListMode = {
  DISABLED: "DISABLED",
} as const;

export type OfflineLocalListModeName =
  (typeof OfflineLocalListMode)[keyof typeof OfflineLocalListMode];

export const OFFLINE_LOCAL_LIST_MODE: OfflineLocalListModeName =
  OfflineLocalListMode.DISABLED;

export function currentOfflineLocalListMode(): OfflineLocalListModeName {
  return OFFLINE_LOCAL_LIST_MODE;
}

export function maySyncLocalListToCharger(): boolean {
  return currentOfflineLocalListMode() !== OfflineLocalListMode.DISABLED;
}

export function mayAuthorizeIdTokenFromLocalListOffline(): boolean {
  return currentOfflineLocalListMode() !== OfflineLocalListMode.DISABLED;
}

export function sendLocalListEnabled(): boolean {
  return maySyncLocalListToCharger();
}

export type OfflineIdTokenLocalListStatusLike = {
  offlineLocalListMode: string;
  sendLocalListEnabled: boolean;
  localListSyncAllowed: boolean;
  offlineIdTokenAuthorizationAllowed: boolean;
  commercialActivationWired: boolean;
};

export function interpretOfflineIdTokenStatus(
  _status?: OfflineIdTokenLocalListStatusLike | null,
): {
  mode: typeof OFFLINE_LOCAL_LIST_MODE;
  sendLocalListEnabled: boolean;
  localListSyncAllowed: boolean;
  offlineIdTokenAuthorizationAllowed: boolean;
  commercialActivationWired: boolean;
  detail: string;
} {
  return {
    mode: OFFLINE_LOCAL_LIST_MODE,
    sendLocalListEnabled: false,
    localListSyncAllowed: false,
    offlineIdTokenAuthorizationAllowed: false,
    commercialActivationWired: false,
    detail:
      "OfflineLocalListMode DISABLED. SendLocalList and charger offline idToken accept stay off; CommercialActivationGate stays unwired.",
  };
}

export function presentationFlags(): {
  sendLocalListEnabled: boolean;
  localListSyncAllowed: boolean;
  offlineAuthorizeAllowed: boolean;
} {
  return {
    sendLocalListEnabled: sendLocalListEnabled(),
    localListSyncAllowed: maySyncLocalListToCharger(),
    offlineAuthorizeAllowed: mayAuthorizeIdTokenFromLocalListOffline(),
  };
}
