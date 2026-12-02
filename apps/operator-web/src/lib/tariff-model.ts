import type { TariffSnapshot } from "./tariff-api";
import {
  interpretTariffGates,
  type TariffGateInterpretation,
  type TariffVersionLike,
} from "./tariff-policy";

export type TariffAvailability = "live" | "unavailable" | "empty";

export type TariffVersionPresentation = {
  id: string;
  scope: string;
  status: string;
  version: number;
  currency: string;
  effectiveLabel: string;
  scopeLabel: string;
  componentCount: number;
  componentSummary: string;
};

export type TariffPresentationModel = {
  availability: TariffAvailability;
  errorMessage: string | null;
  gate: TariffGateInterpretation;
  versionCount: number | null;
  items: TariffVersionPresentation[];
};

function scopeLabel(version: TariffVersionLike): string {
  if (version.evseId != null) {
    return `EVSE ${version.evseId}${version.stationId ? ` @ ${version.stationId}` : ""}`;
  }
  if (version.stationId) return `station ${version.stationId}`;
  if (version.siteId) return `site ${version.siteId}`;
  return "organization";
}

function toItem(version: TariffVersionLike): TariffVersionPresentation {
  return {
    id: version.id,
    scope: version.scope,
    status: version.status,
    version: version.version,
    currency: version.currency,
    effectiveLabel:
      version.effectiveTo == null
        ? version.effectiveFrom
        : `${version.effectiveFrom} → ${version.effectiveTo}`,
    scopeLabel: scopeLabel(version),
    componentCount: version.components.length,
    componentSummary: version.components
      .map(c => `${c.type}@${c.unitPriceLkr}`)
      .join(", "),
  };
}

/**
 * Builds PAY-01 presentation without enabling payment capture.
 */
export function buildTariffModel(snapshot: TariffSnapshot): TariffPresentationModel {
  const gate = interpretTariffGates();
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate,
      versionCount: null,
      items: [],
    };
  }

  if (snapshot.versions.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      versionCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    versionCount: snapshot.versions.length,
    items: snapshot.versions.map(toItem),
  };
}
