/**
 * ADM-05 settlement/reporting export policy.
 * Roaming partner exports stay disabled; never invent revenue.
 */

export type RoamingExportMode = "DISABLED";

export const ROAMING_EXPORT_MODE: RoamingExportMode = "DISABLED";

export function mayExportRoamingPartnerSettlement(): boolean {
  return ROAMING_EXPORT_MODE !== "DISABLED";
}

export function mayInventMissingRevenue(): boolean {
  return false;
}

/** Prefix formula-like cells so spreadsheets do not execute them. */
export function csvSafeCell(value: string): string {
  if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
    return `'${value}`;
  }
  if (value.includes(",") || value.includes('"') || value.includes("\n")) {
    return `"${value.replaceAll('"', '""')}"`;
  }
  return value;
}

export type SettlementExportStatusLike = {
  roamingExportMode: string;
  roamingExportEnabled: boolean;
  maxExportRows: number;
};

export type SettlementExportGateInterpretation = {
  roamingExportEnabled: boolean;
  roamingModeLabel: RoamingExportMode;
  maxExportRows: number | null;
  detail: string;
};

/**
 * Fail-closed ADM-05 gate interpretation for operator UI.
 * GraphQL ENABLED claims still render as DISABLED.
 */
export function interpretSettlementExportStatus(
  status: SettlementExportStatusLike | null | undefined,
): SettlementExportGateInterpretation {
  if (!status) {
    return {
      roamingExportEnabled: false,
      roamingModeLabel: ROAMING_EXPORT_MODE,
      maxExportRows: null,
      detail:
        "Settlement export gates could not be verified — RoamingExportMode stays DISABLED; missing revenue is never invented.",
    };
  }

  const reported = status.roamingExportMode.trim().toUpperCase();
  const honest = reported === "DISABLED" && status.roamingExportEnabled === false;
  return {
    roamingExportEnabled: false,
    roamingModeLabel: ROAMING_EXPORT_MODE,
    maxExportRows: Number.isFinite(status.maxExportRows) ? status.maxExportRows : null,
    detail: honest
      ? `RoamingExportMode is DISABLED (max rows ${status.maxExportRows}). ROAMING_PARTNER exports stay rejected; ledger totals are caller-supplied only.`
      : "RoamingExportMode stays DISABLED regardless of GraphQL claims — roaming partner exports withheld; UI never invents missing revenue.",
  };
}
