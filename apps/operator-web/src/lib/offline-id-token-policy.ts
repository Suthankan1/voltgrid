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
