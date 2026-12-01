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
