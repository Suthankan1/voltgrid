import type { SlaAnalyticsSnapshot, SlaMetricSnapshot } from "./sla-analytics-api";
import {
  interpretSlaAnalyticsStatus,
  mayPublishPublicUptimeClaim,
  type SlaAnalyticsGateInterpretation,
} from "./sla-analytics-policy";

export type SlaAnalyticsAvailability = "live" | "unavailable" | "empty";

export type SlaMetricPresentation = {
  id: string;
  metricType: string;
  windowId: string;
  numerator: number;
  denominator: number;
  ratioBps: number | null;
  sampleSize: number;
  insufficientData: boolean;
  provenance: string;
  computedAt: string;
  publicClaimHonest: boolean;
  mayPublishPublicClaim: boolean;
};

export type SlaAnalyticsPresentationModel = {
  availability: SlaAnalyticsAvailability;
  errorMessage: string | null;
  claimGate: SlaAnalyticsGateInterpretation;
  metricCount: number | null;
  items: SlaMetricPresentation[];
};

function toItem(metric: SlaMetricSnapshot): SlaMetricPresentation {
  return {
    id: metric.id,
    metricType: metric.metricType,
    windowId: metric.windowId,
    numerator: metric.numerator,
    denominator: metric.denominator,
    ratioBps: metric.ratioBps,
    sampleSize: metric.sampleSize,
    insufficientData: metric.insufficientData,
    provenance: metric.provenance,
    computedAt: metric.computedAt,
    publicClaimHonest: metric.publicUptimeClaimAllowed === false,
    mayPublishPublicClaim: mayPublishPublicUptimeClaim({
      insufficientData: metric.insufficientData,
      denominator: metric.denominator,
    }),
  };
}

/**
 * Builds OPS-04 SLA analytics presentation without enabling public uptime claims.
 */
export function buildSlaAnalyticsModel(
  snapshot: SlaAnalyticsSnapshot,
): SlaAnalyticsPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      claimGate: interpretSlaAnalyticsStatus(null),
      metricCount: null,
      items: [],
    };
  }

  const claimGate = interpretSlaAnalyticsStatus(snapshot.status);
  if (snapshot.metrics.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      claimGate,
      metricCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    claimGate,
    metricCount: snapshot.metrics.length,
    items: snapshot.metrics.map(toItem),
  };
}
