/**
 * Fail-closed presentation policy for OPS-03 notification outbox.
 * Paid messaging providers stay DISABLED; SENT_LOCAL is never remote delivery.
 */

export type NotificationProviderStatusPayload = {
  paidProviderMode: string;
  paidProviderEnabled: boolean;
  remoteDeliveryClaimAllowed: boolean;
};

export type NotificationOutboxEntryPayload = {
  id: string;
  organizationId: string;
  recipientSubjectId: string;
  channel: string;
  eventType: string;
  locale: string;
  templateKey: string;
  payloadRedacted: string;
  status: string;
  attemptCount: number;
  lastError: string | null;
  createdAt: string;
  updatedAt: string;
  remoteDeliveryClaimed: boolean;
  paidProviderMode: string;
};

export const DISABLED_NOTIFICATION_PROVIDER_STATUS: NotificationProviderStatusPayload =
  {
    paidProviderMode: "DISABLED",
    paidProviderEnabled: false,
    remoteDeliveryClaimAllowed: false,
  };

function isBoolean(value: unknown): value is boolean {
  return typeof value === "boolean";
}

function isNonEmptyString(value: unknown): value is string {
  return typeof value === "string" && value.trim() !== "";
}

export function validNotificationProviderStatus(
  value: unknown,
): value is NotificationProviderStatusPayload {
  if (!value || typeof value !== "object") return false;
  const row = value as Record<string, unknown>;
  return (
    isNonEmptyString(row.paidProviderMode) &&
    isBoolean(row.paidProviderEnabled) &&
    isBoolean(row.remoteDeliveryClaimAllowed)
  );
}

export function validNotificationOutboxEntry(
  value: unknown,
): value is NotificationOutboxEntryPayload {
  if (!value || typeof value !== "object") return false;
  const row = value as Record<string, unknown>;
  return (
    isNonEmptyString(row.id) &&
    isNonEmptyString(row.organizationId) &&
    isNonEmptyString(row.recipientSubjectId) &&
    isNonEmptyString(row.channel) &&
    isNonEmptyString(row.eventType) &&
    isNonEmptyString(row.locale) &&
    isNonEmptyString(row.templateKey) &&
    typeof row.payloadRedacted === "string" &&
    isNonEmptyString(row.status) &&
    typeof row.attemptCount === "number" &&
    Number.isFinite(row.attemptCount) &&
    isNonEmptyString(row.createdAt) &&
    isNonEmptyString(row.updatedAt) &&
    isBoolean(row.remoteDeliveryClaimed) &&
    isNonEmptyString(row.paidProviderMode) &&
    (row.lastError === null ||
      row.lastError === undefined ||
      typeof row.lastError === "string")
  );
}

export function interpretNotificationProviderStatus(
  payload: NotificationProviderStatusPayload | null | undefined,
): {
  status: NotificationProviderStatusPayload;
  paidProviderEnabled: boolean;
  remoteDeliveryClaimAllowed: boolean;
  detail: string;
} {
  if (!payload) {
    return {
      status: DISABLED_NOTIFICATION_PROVIDER_STATUS,
      paidProviderEnabled: false,
      remoteDeliveryClaimAllowed: false,
      detail: "provider status missing — paid messaging withheld",
    };
  }

  const suspicious =
    payload.paidProviderEnabled ||
    payload.remoteDeliveryClaimAllowed ||
    payload.paidProviderMode.trim().toUpperCase() !== "DISABLED";

  return {
    status: { ...DISABLED_NOTIFICATION_PROVIDER_STATUS },
    paidProviderEnabled: false,
    remoteDeliveryClaimAllowed: false,
    detail: suspicious
      ? "refusing paid-provider / remote-delivery claims while PaidMessagingProviderMode stays DISABLED"
      : "PaidMessagingProviderMode DISABLED; SENT_LOCAL is sandbox capture only",
  };
}

export function normalizeNotificationOutboxEntry(
  value: NotificationOutboxEntryPayload,
): NotificationOutboxEntryPayload {
  return {
    ...value,
    lastError:
      value.lastError === undefined || value.lastError === null
        ? null
        : value.lastError,
    remoteDeliveryClaimed: false,
    paidProviderMode: "DISABLED",
  };
}
