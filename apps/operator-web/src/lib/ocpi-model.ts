import type { OcpiCredentialHandshake, OcpiSnapshot } from "./ocpi-api";
import {
  interpretOcpiStatus,
  mayEnableLiveOcpiModule,
  maySyncLiveOcpiPartnerData,
  type OcpiGateInterpretation,
} from "./ocpi-policy";

export type OcpiAvailability = "live" | "unavailable" | "empty";

export type OcpiHandshakePresentation = {
  id: string;
  role: string;
  partnerPartyId: string;
  status: string;
  targetVersion: string;
  modulesAdvertisedLabel: string;
  modulesLiveEnabledCount: number;
  liveSyncAuthorizedClaim: boolean;
  liveSyncAuthorizedHonest: boolean;
  liveModulesHonest: boolean;
  tokenAFingerprint: string;
  createdAt: string;
};

export type OcpiPresentationModel = {
  availability: OcpiAvailability;
  errorMessage: string | null;
  gate: OcpiGateInterpretation;
  handshakeCount: number | null;
  items: OcpiHandshakePresentation[];
};

function toItem(handshake: OcpiCredentialHandshake): OcpiHandshakePresentation {
  const liveModulesHonest = handshake.modulesLiveEnabled.every(
    moduleName => mayEnableLiveOcpiModule(moduleName),
  );
  return {
    id: handshake.id,
    role: handshake.role,
    partnerPartyId: handshake.partnerPartyId,
    status: handshake.status,
    targetVersion: handshake.targetVersion,
    modulesAdvertisedLabel:
      handshake.modulesAdvertised.length > 0
        ? handshake.modulesAdvertised.join(", ")
        : "none",
    modulesLiveEnabledCount: handshake.modulesLiveEnabled.length,
    liveSyncAuthorizedClaim: handshake.liveSyncAuthorized,
    liveSyncAuthorizedHonest:
      maySyncLiveOcpiPartnerData() && handshake.liveSyncAuthorized,
    liveModulesHonest,
    tokenAFingerprint: handshake.tokenAFingerprintSha256,
    createdAt: handshake.createdAt,
  };
}

/**
 * Builds INT-01 OCPI presentation without inventing live partner sync.
 */
export function buildOcpiModel(snapshot: OcpiSnapshot): OcpiPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretOcpiStatus(null),
      handshakeCount: null,
      items: [],
    };
  }

  const gate = interpretOcpiStatus(snapshot.status);
  if (snapshot.handshakes.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      handshakeCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    handshakeCount: snapshot.handshakes.length,
    items: snapshot.handshakes.map(toItem),
  };
}
