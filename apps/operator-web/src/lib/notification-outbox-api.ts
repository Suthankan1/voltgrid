import { getAuthHeaders } from "./auth";
import {
  DISABLED_NOTIFICATION_PROVIDER_STATUS,
  interpretNotificationProviderStatus,
  normalizeNotificationOutboxEntry,
  validNotificationOutboxEntry,
  validNotificationProviderStatus,
  type NotificationOutboxEntryPayload,
  type NotificationProviderStatusPayload,
} from "./notification-outbox-policy";

export type {
  NotificationOutboxEntryPayload,
  NotificationProviderStatusPayload,
} from "./notification-outbox-policy";
export {
  DISABLED_NOTIFICATION_PROVIDER_STATUS,
  interpretNotificationProviderStatus,
  normalizeNotificationOutboxEntry,
  validNotificationOutboxEntry,
  validNotificationProviderStatus,
} from "./notification-outbox-policy";

const OUTBOX_QUERY = `
  query OperatorNotificationOutbox($organizationId: String) {
    notificationProviderStatus(organizationId: $organizationId) {
      paidProviderMode
      paidProviderEnabled
      remoteDeliveryClaimAllowed
    }
    notificationOutbox(organizationId: $organizationId) {
      id
      organizationId
      recipientSubjectId
      channel
      eventType
      locale
      templateKey
      payloadRedacted
      status
      attemptCount
      lastError
      createdAt
      updatedAt
      remoteDeliveryClaimed
      paidProviderMode
    }
  }
`;

export type NotificationOutboxSnapshot =
  | {
      state: "live";
      organizationId: string;
      provider: NotificationProviderStatusPayload;
      providerDetail: string;
      entries: NotificationOutboxEntryPayload[];
    }
  | {
      state: "unavailable" | "missing";
      organizationId: string;
      provider: NotificationProviderStatusPayload;
      providerDetail: string;
      message: string;
      entries: NotificationOutboxEntryPayload[];
    };

export async function getNotificationOutboxSnapshot(
  organizationId: string | null | undefined,
): Promise<NotificationOutboxSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const withheld = interpretNotificationProviderStatus(null);

  if (!org) {
    return {
      state: "missing",
      organizationId: "",
      provider: withheld.status,
      providerDetail: withheld.detail,
      message: "Organization context is required to load notification outbox.",
      entries: [],
    };
  }

  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      organizationId: org,
      provider: withheld.status,
      providerDetail: withheld.detail,
      message: "Operations API is not configured.",
      entries: [],
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: OUTBOX_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        organizationId: org,
        provider: withheld.status,
        providerDetail: withheld.detail,
        message: `Operations API returned HTTP ${response.status}.`,
        entries: [],
      };
    }

    const payload = (await response.json()) as {
      data?: {
        notificationProviderStatus?: unknown;
        notificationOutbox?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    const rawProvider = payload.data?.notificationProviderStatus;
    const interpreted = validNotificationProviderStatus(rawProvider)
      ? interpretNotificationProviderStatus(rawProvider)
      : withheld;

    const rawEntries = payload.data?.notificationOutbox;
    if (!Array.isArray(rawEntries) || payload.errors?.length) {
      return {
        state: "unavailable",
        organizationId: org,
        provider: interpreted.status,
        providerDetail: interpreted.detail,
        message: "Notification outbox could not be loaded.",
        entries: [],
      };
    }

    const entries: NotificationOutboxEntryPayload[] = [];
    for (const row of rawEntries) {
      if (!validNotificationOutboxEntry(row)) {
        return {
          state: "unavailable",
          organizationId: org,
          provider: interpreted.status,
          providerDetail: interpreted.detail,
          message: "Notification outbox response failed validation.",
          entries: [],
        };
      }
      entries.push(normalizeNotificationOutboxEntry(row));
    }

    return {
      state: "live",
      organizationId: org,
      provider: interpreted.status,
      providerDetail: interpreted.detail,
      entries,
    };
  } catch {
    return {
      state: "unavailable",
      organizationId: org,
      provider: withheld.status,
      providerDetail: withheld.detail,
      message: "Operations API could not be reached for notification outbox.",
      entries: [],
    };
  }
}
