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
