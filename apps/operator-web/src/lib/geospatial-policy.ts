/**
 * CORE-02 site geospatial policy.
 * Licensed map tiles stay DISABLED; CommercialActivationGate stays unwired.
 * Coordinates are pair-validated; unknown (both null) remains valid.
 */

export type MapProviderMode = "DISABLED";

export const MAP_PROVIDER_MODE: MapProviderMode = "DISABLED";

export type GeospatialGateLike = {
  mapProviderMode: string;
  licensedMapTiles: boolean;
  commercialActivationWired: boolean;
};

export type GeospatialGateInterpretation = {
  mapProviderMode: MapProviderMode;
  licensedMapTiles: boolean;
  commercialActivationWired: boolean;
  detail: string;
};

export const DISABLED_GEOSPATIAL_GATE: GeospatialGateLike = {
  mapProviderMode: "DISABLED",
  licensedMapTiles: false,
  commercialActivationWired: false,
};

export function mayRenderLicensedMapTiles(): boolean {
  return false;
}

export function mayWireCommercialActivation(): boolean {
  return false;
}

/**
 * Fail-closed CORE-02 map / commercial gates for operator UI.
 * GraphQL true / ENABLED echoes still render as DISABLED / false.
 */
export function interpretGeospatialGate(
  gate: GeospatialGateLike | null | undefined,
): GeospatialGateInterpretation {
  if (!gate) {
    return {
      mapProviderMode: MAP_PROVIDER_MODE,
      licensedMapTiles: false,
      commercialActivationWired: false,
      detail:
        "Geospatial gates could not be verified — licensed map tiles stay DISABLED and CommercialActivationGate stays unwired.",
    };
  }

  const reported = gate.mapProviderMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    gate.licensedMapTiles === true ||
    gate.commercialActivationWired === true;

  return {
    mapProviderMode: MAP_PROVIDER_MODE,
    licensedMapTiles: false,
    commercialActivationWired: false,
    detail: suspicious
      ? "Geospatial gates stay fail-closed — licensed map tiles stay DISABLED and CommercialActivationGate stays unwired regardless of GraphQL echoes."
      : "Licensed map tiles stay DISABLED; CommercialActivationGate stays unwired. Unknown coordinates remain unknown.",
  };
}

export type CoordinatePairResult =
  | { ok: true; kind: "unknown" | "known" }
  | { ok: false; reason: string };

/**
 * Mirrors SiteGeospatialValidator: both present or both unknown; range checks.
 */
export function validateCoordinatePair(
  latitude: number | null | undefined,
  longitude: number | null | undefined,
): CoordinatePairResult {
  const latMissing = latitude === null || latitude === undefined;
  const lngMissing = longitude === null || longitude === undefined;
  if (latMissing !== lngMissing) {
    return {
      ok: false,
      reason: "latitude and longitude must both be present or both unknown",
    };
  }
  if (latMissing && lngMissing) {
    return { ok: true, kind: "unknown" };
  }
  const lat = latitude as number;
  const lng = longitude as number;
  if (!Number.isFinite(lat) || lat < -90 || lat > 90) {
    return { ok: false, reason: "latitude out of range [-90, 90]" };
  }
  if (!Number.isFinite(lng) || lng < -180 || lng > 180) {
    return { ok: false, reason: "longitude out of range [-180, 180]" };
  }
  return { ok: true, kind: "known" };
}

export function formatCoordinateLabel(
  latitude: number | null | undefined,
  longitude: number | null | undefined,
): string {
  const result = validateCoordinatePair(latitude, longitude);
  if (!result.ok) {
    return `Invalid pair (${result.reason})`;
  }
  if (result.kind === "unknown") {
    return "Unknown (both null)";
  }
  return `${latitude}, ${longitude}`;
}
