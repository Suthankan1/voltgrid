import type { GeospatialSnapshot, SiteGeospatialRecord } from "./geospatial-api";
import {
  formatCoordinateLabel,
  interpretGeospatialGate,
  mayRenderLicensedMapTiles,
  validateCoordinatePair,
  type GeospatialGateInterpretation,
} from "./geospatial-policy";

export type GeospatialAvailability = "live" | "unavailable" | "empty" | "missing";

export type SiteGeospatialPresentation = {
  id: string;
  name: string;
  status: string;
  coordinateLabel: string;
  coordinateKind: "unknown" | "known" | "invalid";
  accessibilityStatus: string;
  timezone: string | null;
  coordinateSource: string | null;
  metadataVersion: number;
  mapTilesClaim: boolean;
};

export type GeospatialPresentationModel = {
  availability: GeospatialAvailability;
  errorMessage: string | null;
  gate: GeospatialGateInterpretation;
  siteCount: number | null;
  knownCoordinateCount: number | null;
  unknownCoordinateCount: number | null;
  items: SiteGeospatialPresentation[];
  mapTilesHonest: boolean;
};

function toItem(site: SiteGeospatialRecord): SiteGeospatialPresentation {
  const pair = validateCoordinatePair(site.latitude, site.longitude);
  return {
    id: site.id,
    name: site.name,
    status: site.status,
    coordinateLabel: formatCoordinateLabel(site.latitude, site.longitude),
    coordinateKind: pair.ok ? pair.kind : "invalid",
    accessibilityStatus: site.accessibilityStatus,
    timezone: site.timezone,
    coordinateSource: site.coordinateSource,
    metadataVersion: site.metadataVersion,
    mapTilesClaim: false,
  };
}

/**
 * Builds CORE-02 geospatial presentation without inventing coordinates
 * or enabling licensed map tiles.
 */
export function buildGeospatialModel(
  snapshot: GeospatialSnapshot,
): GeospatialPresentationModel {
  const gate = interpretGeospatialGate(snapshot.gate);
  const mapTilesHonest = mayRenderLicensedMapTiles() && gate.licensedMapTiles;

  if (snapshot.state !== "live") {
    return {
      availability: snapshot.state === "missing" ? "missing" : "unavailable",
      errorMessage: snapshot.message,
      gate,
      siteCount: null,
      knownCoordinateCount: null,
      unknownCoordinateCount: null,
      items: [],
      mapTilesHonest,
    };
  }

  const items = snapshot.sites
    .slice()
    .sort((a, b) => a.name.localeCompare(b.name, "en") || a.id.localeCompare(b.id, "en"))
    .map(toItem);

  if (items.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteCount: 0,
      knownCoordinateCount: 0,
      unknownCoordinateCount: 0,
      items: [],
      mapTilesHonest,
    };
  }

  const knownCoordinateCount = items.filter(i => i.coordinateKind === "known").length;
  const unknownCoordinateCount = items.filter(i => i.coordinateKind === "unknown").length;

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteCount: items.length,
    knownCoordinateCount,
    unknownCoordinateCount,
    items,
    mapTilesHonest,
  };
}
