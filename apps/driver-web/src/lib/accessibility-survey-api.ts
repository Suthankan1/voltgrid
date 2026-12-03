import {
  interpretAccessibilitySurveyGate,
  interpretVerifiedAccessibleSites,
  type AccessibilitySurveyStatusGateLike,
  type SiteAccessibilitySurveyLike,
} from "./accessibility-survey-profile-policy";
import type { AccessibilityAttributeValue } from "./accessibility-discovery-policy";

export type AccessibilitySurveySnapshot =
  | {
      state: "live";
      gate: AccessibilitySurveyStatusGateLike;
      surveys: SiteAccessibilitySurveyLike[];
      includeStale: boolean;
      gateInterpretation: ReturnType<typeof interpretAccessibilitySurveyGate>;
      interpretation: ReturnType<typeof interpretVerifiedAccessibleSites>;
    }
  | {
      state: "unavailable";
      message: string;
      includeStale: boolean;
      gateInterpretation: ReturnType<typeof interpretAccessibilitySurveyGate>;
      interpretation: ReturnType<typeof interpretVerifiedAccessibleSites>;
    };

const ACCESSIBILITY_QUERY = `
  query DriverAccessibilityDiscovery($organizationId: ID!, $includeStale: Boolean!) {
    accessibilitySurveyStatus(organizationId: $organizationId) {
      inferenceMode
      inferenceAllowed
      surveyRecordingAllowed
      unknownDistinctFromNo
    }
    verifiedWheelchairAccessibleSites(organizationId: $organizationId, includeStale: $includeStale) {
      id
      organizationId
      siteId
      surveyAt
      source
      surveyedBy
      wheelchairAccess
      accessibleParking
      connectorReach
      approachPath
      lighting
      assistanceAvailable
      notes
      status
      stale
      createdAt
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

export function resolveIncludeStaleSurveys(): boolean {
  const raw =
    typeof process !== "undefined" && process.env?.DRIVER_ACCESSIBILITY_INCLUDE_STALE
      ? process.env.DRIVER_ACCESSIBILITY_INCLUDE_STALE.trim().toLowerCase()
      : "";
  return raw === "1" || raw === "true" || raw === "yes";
}

function parseAttribute(value: unknown): AccessibilityAttributeValue | null {
  if (value === "UNKNOWN" || value === "VERIFIED_YES" || value === "VERIFIED_NO") {
    return value;
  }
  return null;
}

function parseGate(value: unknown): AccessibilitySurveyStatusGateLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.inferenceMode !== "string" ||
    typeof node.inferenceAllowed !== "boolean" ||
    typeof node.surveyRecordingAllowed !== "boolean" ||
    typeof node.unknownDistinctFromNo !== "boolean"
  ) {
    return null;
  }
  return {
    inferenceMode: node.inferenceMode,
    inferenceAllowed: node.inferenceAllowed,
    surveyRecordingAllowed: node.surveyRecordingAllowed,
    unknownDistinctFromNo: node.unknownDistinctFromNo,
  };
}

function parseSurvey(value: unknown): SiteAccessibilitySurveyLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  const wheelchairAccess = parseAttribute(node.wheelchairAccess);
  const accessibleParking = parseAttribute(node.accessibleParking);
  const connectorReach = parseAttribute(node.connectorReach);
  const approachPath = parseAttribute(node.approachPath);
  const lighting = parseAttribute(node.lighting);
  const assistanceAvailable = parseAttribute(node.assistanceAvailable);
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.surveyAt !== "string" ||
    typeof node.source !== "string" ||
    typeof node.surveyedBy !== "string" ||
    wheelchairAccess == null ||
    accessibleParking == null ||
    connectorReach == null ||
    approachPath == null ||
    lighting == null ||
    assistanceAvailable == null ||
    typeof node.status !== "string" ||
    typeof node.stale !== "boolean" ||
    typeof node.createdAt !== "string" ||
    (node.notes !== null && node.notes !== undefined && typeof node.notes !== "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    surveyAt: node.surveyAt,
    source: node.source,
    surveyedBy: node.surveyedBy,
    wheelchairAccess,
    accessibleParking,
    connectorReach,
    approachPath,
    lighting,
    assistanceAvailable,
    notes: typeof node.notes === "string" ? node.notes : null,
    status: node.status,
    stale: node.stale,
    createdAt: node.createdAt,
  };
}

export async function getAccessibilitySurveySnapshot(options: {
  organizationId: string | null;
  includeStale?: boolean;
  authHeaders?: Record<string, string>;
}): Promise<AccessibilitySurveySnapshot> {
  const includeStale =
    typeof options.includeStale === "boolean"
      ? options.includeStale
      : resolveIncludeStaleSurveys();
  const unavailableGate = interpretAccessibilitySurveyGate(null);
  const emptyInterpretation = interpretVerifiedAccessibleSites(null);

  if (!options.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load verified accessibility surveys.",
      includeStale,
      gateInterpretation: unavailableGate,
      interpretation: emptyInterpretation,
    };
  }

  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "STATION_GRAPHQL_URL is not configured.",
      includeStale,
      gateInterpretation: unavailableGate,
      interpretation: emptyInterpretation,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "content-type": "application/json",
        ...resolveAuthHeaders(options.authHeaders),
      },
      body: JSON.stringify({
        query: ACCESSIBILITY_QUERY,
        variables: {
          organizationId: options.organizationId,
          includeStale,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });
    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Accessibility GraphQL HTTP ${response.status}.`,
        includeStale,
        gateInterpretation: unavailableGate,
        interpretation: emptyInterpretation,
      };
    }
    const payload = (await response.json()) as {
      data?: {
        accessibilitySurveyStatus?: unknown;
        verifiedWheelchairAccessibleSites?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };
    if (payload.errors?.length) {
      return {
        state: "unavailable",
        message: "Accessibility data could not be loaded.",
        includeStale,
        gateInterpretation: unavailableGate,
        interpretation: emptyInterpretation,
      };
    }
    const gate = parseGate(payload.data?.accessibilitySurveyStatus);
    if (!gate) {
      return {
        state: "unavailable",
        message: "Accessibility survey status payload was malformed.",
        includeStale,
        gateInterpretation: unavailableGate,
        interpretation: emptyInterpretation,
      };
    }
    const rawList = payload.data?.verifiedWheelchairAccessibleSites;
    if (!Array.isArray(rawList)) {
      return {
        state: "unavailable",
        message: "Verified accessibility list payload was malformed.",
        includeStale,
        gateInterpretation: interpretAccessibilitySurveyGate(gate),
        interpretation: emptyInterpretation,
      };
    }
    const surveys: SiteAccessibilitySurveyLike[] = [];
    for (const raw of rawList) {
      const survey = parseSurvey(raw);
      if (!survey || survey.organizationId !== options.organizationId || survey.status !== "ACTIVE"
          || survey.wheelchairAccess !== "VERIFIED_YES" || (survey.stale && !includeStale)) {
        return {
          state: "unavailable",
          message: "A verified accessibility survey row was malformed.",
          includeStale,
          gateInterpretation: interpretAccessibilitySurveyGate(gate),
          interpretation: emptyInterpretation,
        };
      }
      surveys.push(survey);
    }
    return {
      state: "live",
      gate,
      surveys,
      includeStale,
      gateInterpretation: interpretAccessibilitySurveyGate(gate),
      interpretation: interpretVerifiedAccessibleSites(surveys),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Accessibility data could not be loaded.",
      includeStale,
      gateInterpretation: unavailableGate,
      interpretation: emptyInterpretation,
    };
  }
}
