/**
 * ENR-04 demand response / V2G policy.
 * Grid export and bidirectional dispatch stay disabled.
 */

export type V2gActivationMode = "DISABLED";

export const V2G_ACTIVATION_MODE: V2gActivationMode = "DISABLED";

export function mayAuthorizeGridExport(): boolean {
  return V2G_ACTIVATION_MODE !== "DISABLED";
}

export function mayDispatchBidirectionalSession(): boolean {
  return false;
}

export function exportWithinLimit(plannedExportWatts: number, exportLimitWatts: number): boolean {
  return plannedExportWatts >= 0 && plannedExportWatts <= exportLimitWatts;
}

export function enrollmentEligible(args: {
  driverOptIn: boolean;
  vehicleCompatible: boolean;
  evseCompatible: boolean;
  protocolSupportsBidirectional: boolean;
}): boolean {
  return (
    args.driverOptIn &&
    args.vehicleCompatible &&
    args.evseCompatible &&
    args.protocolSupportsBidirectional
  );
}

export type V2gStatusLike = {
  activationMode: string;
  gridExportAllowed: boolean;
  bidirectionalDispatchAllowed: boolean;
  optInRecordingAllowed: boolean;
};

export type V2gGateInterpretation = {
  activationMode: V2gActivationMode;
  gridExportAllowed: boolean;
  bidirectionalDispatchAllowed: boolean;
  optInRecordingAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed ENR-04 activation gates for operator UI.
 * GraphQL ENABLED / true export echoes still render as DISABLED / false.
 */
export function interpretV2gStatus(
  status: V2gStatusLike | null | undefined,
): V2gGateInterpretation {
  if (!status) {
    return {
      activationMode: V2G_ACTIVATION_MODE,
      gridExportAllowed: false,
      bidirectionalDispatchAllowed: false,
      optInRecordingAllowed: false,
      detail:
        "V2G gates could not be verified — grid export and bidirectional dispatch stay DISABLED.",
    };
  }

  const reported = status.activationMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    status.gridExportAllowed === true ||
    status.bidirectionalDispatchAllowed === true;

  return {
    activationMode: V2G_ACTIVATION_MODE,
    gridExportAllowed: false,
    bidirectionalDispatchAllowed: false,
    optInRecordingAllowed: status.optInRecordingAllowed === true,
    detail: suspicious
      ? "V2gActivationMode stays DISABLED — grid export and bidirectional dispatch remain withheld regardless of GraphQL echoes."
      : "V2gActivationMode is DISABLED. Opt-in recording may proceed; grid export and bidirectional dispatch stay withheld.",
  };
}

