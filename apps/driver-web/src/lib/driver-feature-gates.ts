/**
 * Product capability gates for the driver shell.
 * Unverified journeys stay disabled — no live charger commands or licensed payment capture.
 */
export const DriverFeatureGates = {
  liveRemoteStartStop: false,
  licensedPaymentCapture: false,
  licensedMapTiles: false,
  offlineSensitiveFinancialCache: false,
  nativeTranslationReviewComplete: false,
  /** Charger-local offline auth/start — distinct from PWA shell offline (OPS-05). */
  chargerOfflineAuthorization: false,
  universalOfflineStart: false,
} as const;

export type DriverFeatureGate = keyof typeof DriverFeatureGates;

export function isFeatureEnabled(gate: DriverFeatureGate): boolean {
  return DriverFeatureGates[gate];
}

export function assertLiveActionsDisabled(): void {
  if (DriverFeatureGates.liveRemoteStartStop) {
    throw new Error("Live remote start/stop must remain disabled in this foundation");
  }
  if (DriverFeatureGates.licensedPaymentCapture) {
    throw new Error("Licensed payment capture must remain disabled in this foundation");
  }
}
