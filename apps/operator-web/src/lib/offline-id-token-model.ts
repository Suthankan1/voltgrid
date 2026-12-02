import type { OfflineIdTokenSnapshot } from "./offline-id-token-api";
import {
  OFFLINE_LOCAL_LIST_MODE,
  presentationFlags,
} from "./offline-id-token-policy";

export type OfflineIdTokenAvailability = "live" | "unavailable";

export type OfflineIdTokenPresentationModel = {
  availability: OfflineIdTokenAvailability;
  errorMessage: string | null;
  gateDetail: string;
  modeLabel: typeof OFFLINE_LOCAL_LIST_MODE;
  sendLocalListEnabled: boolean;
  localListSyncAllowed: boolean;
  offlineAuthorizeAllowed: boolean;
  commercialActivationWired: boolean;
};

/**
 * Builds AUTH-02 presentation without enabling SendLocalList or offline authorize.
 */
export function buildOfflineIdTokenModel(
  snapshot: OfflineIdTokenSnapshot,
): OfflineIdTokenPresentationModel {
  const flags = presentationFlags();
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gateDetail: snapshot.gateDetail,
      modeLabel: OFFLINE_LOCAL_LIST_MODE,
      sendLocalListEnabled: flags.sendLocalListEnabled,
      localListSyncAllowed: flags.localListSyncAllowed,
      offlineAuthorizeAllowed: flags.offlineAuthorizeAllowed,
      commercialActivationWired: false,
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gateDetail: snapshot.gateDetail,
    modeLabel: OFFLINE_LOCAL_LIST_MODE,
    sendLocalListEnabled: false,
    localListSyncAllowed: false,
    offlineAuthorizeAllowed: false,
    commercialActivationWired: false,
  };
}
