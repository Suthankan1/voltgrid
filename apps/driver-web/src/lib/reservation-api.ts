import {
  interpretDriverReservations,
  interpretReservationGateStatus,
  type ReservationGateStatusLike,
  type ReservationLike,
} from "./reservation-profile-policy";

export type ReservationsSnapshot =
  | {
      state: "live";
      reservations: ReservationLike[];
      gate: ReservationGateStatusLike;
      interpretation: ReturnType<typeof interpretDriverReservations>;
      gateInterpretation: ReturnType<typeof interpretReservationGateStatus>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretDriverReservations>;
      gateInterpretation: ReturnType<typeof interpretReservationGateStatus>;
    };

const RESERVATIONS_QUERY = `
  query DriverReservations($organizationId: ID!) {
    reservationGateStatus(organizationId: $organizationId) {
      chargerConfirmedMode
      chargerConfirmedEnabled
      paymentCaptureEnabled
      defaultFeeDisclosure
    }
    driverReservations(organizationId: $organizationId) {
      id
      organizationId
      driverSubjectId
      stationId
      evseId
      status
      windowStart
      windowEnd
      expiresAt
      feeDisclosure
      cancellationReason
      capabilityOk
      chargerConfirmed
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function parseGate(value: unknown): ReservationGateStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.chargerConfirmedMode !== "string" ||
    typeof node.chargerConfirmedEnabled !== "boolean" ||
    typeof node.paymentCaptureEnabled !== "boolean" ||
    typeof node.defaultFeeDisclosure !== "string"
  ) {
    return null;
  }
  return {
    chargerConfirmedMode: node.chargerConfirmedMode,
    chargerConfirmedEnabled: node.chargerConfirmedEnabled,
    paymentCaptureEnabled: node.paymentCaptureEnabled,
    defaultFeeDisclosure: node.defaultFeeDisclosure,
  };
}

function parseReservation(value: unknown): ReservationLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.driverSubjectId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.evseId !== "number" ||
    typeof node.status !== "string" ||
    typeof node.windowStart !== "string" ||
    typeof node.windowEnd !== "string" ||
    typeof node.expiresAt !== "string" ||
    typeof node.feeDisclosure !== "string" ||
    typeof node.capabilityOk !== "boolean" ||
    typeof node.chargerConfirmed !== "boolean" ||
    !(node.cancellationReason === null || typeof node.cancellationReason === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    driverSubjectId: node.driverSubjectId,
    stationId: node.stationId,
    evseId: node.evseId,
    status: node.status,
    windowStart: node.windowStart,
    windowEnd: node.windowEnd,
    expiresAt: node.expiresAt,
    feeDisclosure: node.feeDisclosure,
    cancellationReason: node.cancellationReason,
    capabilityOk: node.capabilityOk,
    chargerConfirmed: node.chargerConfirmed,
  };
}

export async function getDriverReservations(input?: {
  organizationId?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<ReservationsSnapshot> {
  const emptyInterp = interpretDriverReservations(null);
  const emptyGate = interpretReservationGateStatus(null);
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization is required for reservations.",
      interpretation: emptyInterp,
      gateInterpretation: emptyGate,
    };
  }

  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      interpretation: emptyInterp,
      gateInterpretation: emptyGate,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify({
        query: RESERVATIONS_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        reservationGateStatus?: unknown;
        driverReservations?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (
      payload.errors?.length ||
      !payload.data?.reservationGateStatus ||
      !Array.isArray(payload.data.driverReservations)
    ) {
      return {
        state: "unavailable",
        message: "Reservations could not be loaded.",
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    const gate = parseGate(payload.data.reservationGateStatus);
    if (!gate) {
      return {
        state: "unavailable",
        message: "Reservation gate status was malformed.",
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    const reservations = payload.data.driverReservations
      .map(parseReservation)
      .filter((row): row is ReservationLike => row !== null);
    if (reservations.length !== payload.data.driverReservations.length) {
      return {
        state: "unavailable",
        message: "Reservation list payload was malformed.",
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    return {
      state: "live",
      reservations,
      gate,
      interpretation: interpretDriverReservations(reservations),
      gateInterpretation: interpretReservationGateStatus(gate),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Reservations request failed.",
      interpretation: emptyInterp,
      gateInterpretation: emptyGate,
    };
  }
}
