import type { OfflineResilienceSnapshot } from "./offline-resilience-api";
import {
  dispositionDisplayFlags,
  type OfflineResilienceGateInterpretation,
} from "./offline-resilience-policy";

export type OfflineResilienceAvailability = "live" | "unavailable";

export type OfflineDispositionPresentation = {
  markPendingCommandUncertain: boolean;
  queueReconciliationCandidate: boolean;
  billingLabel: string;
  offlineStartClaimed: boolean;
  remoteWhileOfflineClaimed: boolean;
  definitiveBillingClaimed: boolean;
  detail: string;
};

export type OfflineResiliencePresentationModel = {
  availability: OfflineResilienceAvailability;
  errorMessage: string | null;
  gate: OfflineResilienceGateInterpretation;
  probeCommandStatus: string | null;
  disposition: OfflineDispositionPresentation | null;
};

/**
 * Builds OPS-05 presentation without enabling offline start or definitive billing.
 */
export function buildOfflineResilienceModel(
  snapshot: OfflineResilienceSnapshot,
): OfflineResiliencePresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: snapshot.gateInterpretation,
      probeCommandStatus: snapshot.probeCommandStatus,
      disposition: null,
    };
  }

  const disposition =
    snapshot.disposition == null
      ? null
      : (() => {
          const flags = dispositionDisplayFlags(snapshot.disposition);
          return {
            markPendingCommandUncertain: snapshot.disposition.markPendingCommandUncertain,
            queueReconciliationCandidate: snapshot.disposition.queueReconciliationCandidate,
            billingLabel: flags.billingLabel,
            offlineStartClaimed: flags.offlineStartClaimed,
            remoteWhileOfflineClaimed: flags.remoteWhileOfflineClaimed,
            definitiveBillingClaimed: flags.definitiveBillingClaimed,
            detail: snapshot.disposition.detail,
          };
        })();

  return {
    availability: "live",
    errorMessage: null,
    gate: snapshot.gateInterpretation,
    probeCommandStatus: snapshot.probeCommandStatus,
    disposition,
  };
}
