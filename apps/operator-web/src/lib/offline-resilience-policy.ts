/**
 * OPS-05 offline resilience operator policy.
 * Charger offline start / live dispatch while offline stay DISABLED.
 */

export type ChargerOfflineCapabilityMode = "DISABLED";
export type LiveHardwareDispatchMode = "DISABLED";

export const CHARGER_OFFLINE_CAPABILITY_MODE: ChargerOfflineCapabilityMode = "DISABLED";
export const LIVE_HARDWARE_DISPATCH_MODE: LiveHardwareDispatchMode = "DISABLED";

export type OfflineResilienceStatusLike = {
  chargerOfflineCapabilityMode: string;
  liveHardwareDispatchMode: string;
  universalOfflineStartAllowed: boolean;
  remoteCommandWhileOfflineAllowed: boolean;
  localOfflineAuthorizationAllowed: boolean;
};

export type OfflineResilienceGateInterpretation = {
  chargerOfflineCapabilityMode: typeof CHARGER_OFFLINE_CAPABILITY_MODE;
  liveHardwareDispatchMode: typeof LIVE_HARDWARE_DISPATCH_MODE;
  universalOfflineStartAllowed: boolean;
  remoteCommandWhileOfflineAllowed: boolean;
  localOfflineAuthorizationAllowed: boolean;
  detail: string;
};

export function mayAllowUniversalOfflineStart(): boolean {
  return CHARGER_OFFLINE_CAPABILITY_MODE !== "DISABLED";
}

export function mayDispatchRemoteWhileOffline(): boolean {
  return (
    CHARGER_OFFLINE_CAPABILITY_MODE !== "DISABLED" &&
    LIVE_HARDWARE_DISPATCH_MODE !== "DISABLED"
  );
}

export function interpretOfflineResilienceStatus(
  status: OfflineResilienceStatusLike | null | undefined,
): OfflineResilienceGateInterpretation {
  return {
    chargerOfflineCapabilityMode: CHARGER_OFFLINE_CAPABILITY_MODE,
    liveHardwareDispatchMode: LIVE_HARDWARE_DISPATCH_MODE,
    universalOfflineStartAllowed: false,
    remoteCommandWhileOfflineAllowed: false,
    localOfflineAuthorizationAllowed: false,
    detail:
      "Charger offline capability DISABLED. Universal offline start and remote dispatch while offline stay off; PENDING disconnects never invent definitive billing.",
  };
}

export function dispositionDisplayFlags(input: {
  allowUniversalOfflineStart: boolean;
  allowRemoteCommandDispatch: boolean;
  billingPosture: string;
}): {
  offlineStartClaimed: boolean;
  remoteWhileOfflineClaimed: boolean;
  definitiveBillingClaimed: boolean;
  billingLabel: string;
} {
  const definitiveBillingClaimed = input.billingPosture === "DEFINITIVE";
  return {
    offlineStartClaimed: mayAllowUniversalOfflineStart() && input.allowUniversalOfflineStart,
    remoteWhileOfflineClaimed:
      mayDispatchRemoteWhileOffline() && input.allowRemoteCommandDispatch,
    definitiveBillingClaimed: false,
    billingLabel:
      input.billingPosture === "QUEUE_RECONCILIATION_CANDIDATE"
        ? "Queue reconciliation candidate (not settlement)"
        : "No definitive billing",
  };
}
