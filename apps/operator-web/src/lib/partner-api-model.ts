import type {
  PartnerApiClient,
  PartnerApiSnapshot,
  PartnerWebhookSubscription,
} from "./partner-api";
import {
  interpretPartnerApiStatus,
  type PartnerApiGateInterpretation,
} from "./partner-api-policy";

export type PartnerApiAvailability = "live" | "unavailable" | "empty";

export type PartnerClientPresentation = {
  id: string;
  clientKeyId: string;
  scopes: string[];
  quotaPerMinute: number;
  status: PartnerApiClient["status"];
  note: string;
  createdAt: string;
  liveTrafficAuthorized: boolean;
  liveClaimHonest: boolean;
};

export type PartnerWebhookPresentation = {
  id: string;
  clientId: string;
  targetUrl: string;
  eventTypes: string[];
  status: PartnerWebhookSubscription["status"];
  note: string;
  createdAt: string;
  liveDeliveryAuthorized: boolean;
  liveClaimHonest: boolean;
};

export type PartnerApiPresentationModel = {
  availability: PartnerApiAvailability;
  errorMessage: string | null;
  gate: PartnerApiGateInterpretation;
  sandboxRegistrationAllowed: boolean;
  maxQuotaPerMinute: number | null;
  clients: PartnerClientPresentation[];
  webhooks: PartnerWebhookPresentation[];
};

function toClient(client: PartnerApiClient): PartnerClientPresentation {
  return {
    id: client.id,
    clientKeyId: client.clientKeyId,
    scopes: client.scopes,
    quotaPerMinute: client.quotaPerMinute,
    status: client.status,
    note: client.note,
    createdAt: client.createdAt,
    liveTrafficAuthorized: false,
    liveClaimHonest: client.liveTrafficAuthorized === false,
  };
}

function toWebhook(hook: PartnerWebhookSubscription): PartnerWebhookPresentation {
  return {
    id: hook.id,
    clientId: hook.clientId,
    targetUrl: hook.targetUrl,
    eventTypes: hook.eventTypes,
    status: hook.status,
    note: hook.note,
    createdAt: hook.createdAt,
    liveDeliveryAuthorized: false,
    liveClaimHonest: hook.liveDeliveryAuthorized === false,
  };
}

/**
 * Builds INT-03 partner API presentation without enabling live traffic/webhooks.
 */
export function buildPartnerApiModel(snapshot: PartnerApiSnapshot): PartnerApiPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretPartnerApiStatus(null),
      sandboxRegistrationAllowed: false,
      maxQuotaPerMinute: null,
      clients: [],
      webhooks: [],
    };
  }

  const gate = interpretPartnerApiStatus(snapshot.status);
  const clients = snapshot.clients.map(toClient);
  const webhooks = snapshot.webhooks.map(toWebhook);
  if (clients.length === 0 && webhooks.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      sandboxRegistrationAllowed: gate.sandboxRegistrationAllowed,
      maxQuotaPerMinute: gate.maxQuotaPerMinute,
      clients,
      webhooks,
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    sandboxRegistrationAllowed: gate.sandboxRegistrationAllowed,
    maxQuotaPerMinute: gate.maxQuotaPerMinute,
    clients,
    webhooks,
  };
}
