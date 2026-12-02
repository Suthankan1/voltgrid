import type { SettlementExportSnapshot } from "./settlement-export-api";
import {
  interpretSettlementExportStatus,
  type SettlementExportGateInterpretation,
} from "./settlement-export-policy";

export type SettlementExportAvailability = "live" | "unavailable";

export type SettlementExportPresentationModel = {
  availability: SettlementExportAvailability;
  errorMessage: string | null;
  gate: SettlementExportGateInterpretation;
  roamingExportEnabled: boolean;
  maxExportRows: number | null;
  scopes: string[];
};

/**
 * Builds ADM-05 settlement export presentation without enabling roaming exports.
 */
export function buildSettlementExportModel(
  snapshot: SettlementExportSnapshot,
): SettlementExportPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretSettlementExportStatus(null),
      roamingExportEnabled: false,
      maxExportRows: null,
      scopes: ["CPO", "HOST"],
    };
  }

  const gate = interpretSettlementExportStatus(snapshot.status);
  return {
    availability: "live",
    errorMessage: null,
    gate,
    roamingExportEnabled: false,
    maxExportRows: gate.maxExportRows,
    // ROAMING_PARTNER stays gated off in UI even if listed server-side.
    scopes: ["CPO", "HOST"],
  };
}
