"use server";

import { getAuthHeaders } from "./auth";

export type DriverQuoteState =
  | { state: "idle" }
  | { state: "unavailable"; message: string }
  | { state: "estimate"; quoteId: string; totalLkr: number; tariffVersionId: string };

const TARGET = `query DriverQuoteTarget($stationId: ID!, $organizationId: ID!) {
  station(id: $stationId, organizationId: $organizationId) { id organizationId siteId }
  stationConnectors(stationId: $stationId) { evseId }
}`;

const QUOTE = `mutation DriverTariffQuote($input: CreateTariffQuoteInput!) {
  createTariffQuote(input: $input) {
    id organizationId stationId evseId tariffVersionId totalLkr currency billOutcome paymentCaptureEnabled
  }
}`;

async function stationRequest(
  endpoint: string,
  auth: Record<string, string>,
  query: string,
  variables: Record<string, unknown>,
) {
  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...auth },
    body: JSON.stringify({ query, variables }),
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(8000),
  });
  if (!response.ok) throw new Error("Station request failed");
  const payload = await response.json();
  if (payload?.errors?.length || !payload?.data) throw new Error("Station request was rejected");
  return payload.data;
}

export async function createDriverQuote(_previous: DriverQuoteState, form: FormData): Promise<DriverQuoteState> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  const auth = await getAuthHeaders();
  const organizationId = auth["X-Tenant-Id"];
  if (!endpoint || !organizationId) {
    return { state: "unavailable", message: "An active driver session and Station Service are required." };
  }

  const stationId = String(form.get("stationId") ?? "").trim();
  const evseId = Number(form.get("evseId"));
  const rawEnergy = String(form.get("energyKwh") ?? "").trim();
  const rawMinutes = String(form.get("durationMinutes") ?? "").trim();
  const energyKwh = Number(rawEnergy);
  const durationMinutes = Number(rawMinutes);
  if (!stationId || stationId.length > 255 || !Number.isSafeInteger(evseId) || evseId < 1 || evseId > 2147483647
      || !rawEnergy || !Number.isFinite(energyKwh) || energyKwh <= 0 || energyKwh > 1000
      || !rawMinutes || !Number.isFinite(durationMinutes) || durationMinutes <= 0 || durationMinutes > 1440) {
    return { state: "unavailable", message: "Enter a charger, EVSE and valid estimated energy and duration." };
  }

  try {
    const target = await stationRequest(endpoint, auth, TARGET, { organizationId, stationId });
    if (target.station?.id !== stationId || target.station.organizationId !== organizationId
        || !Array.isArray(target.stationConnectors)
        || !target.stationConnectors.some((connector: { evseId?: unknown }) => connector?.evseId === evseId)) {
      return { state: "unavailable", message: "Charger or EVSE is unavailable in your organization." };
    }
    const result = await stationRequest(endpoint, auth, QUOTE, { input: {
      organizationId, siteId: target.station.siteId ?? null, stationId, evseId, energyKwh, durationMinutes,
    } });
    const quote = result.createTariffQuote;
    if (quote?.billOutcome !== "CALCULATED" || quote.paymentCaptureEnabled !== false || quote.currency !== "LKR"
        || quote.organizationId !== organizationId || quote.stationId !== stationId || quote.evseId !== evseId
        || typeof quote.id !== "string" || typeof quote.tariffVersionId !== "string"
        || typeof quote.totalLkr !== "number" || !Number.isFinite(quote.totalLkr) || quote.totalLkr < 0) {
      return { state: "unavailable", message: "A tariff estimate could not be calculated for this EVSE." };
    }

    return { state: "estimate", quoteId: quote.id, totalLkr: quote.totalLkr, tariffVersionId: quote.tariffVersionId };
  } catch {
    return { state: "unavailable", message: "A tariff estimate could not be calculated for this EVSE." };
  }
}
