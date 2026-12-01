/**
 * Critical Phase C message keys shared by operator shell and future driver UI.
 * Native-language legal sign-off remains external — catalogs are translation architecture only.
 */
export const MESSAGE_KEYS = [
  "common.language",
  "common.fallbackNotice",
  "common.loading",
  "safety.emergencyStop",
  "safety.callEmergency",
  "safety.stayClear",
  "complaint.fileComplaint",
  "complaint.referenceLabel",
  "complaint.statusOpen",
  "price.estimatedTotal",
  "price.currencyLkr",
  "price.quoteUnavailable",
  "charging.sessionActive",
  "charging.startDenied",
  "charging.stopRequested",
] as const;

export type MessageKey = (typeof MESSAGE_KEYS)[number];

export type MessageCatalog = Record<MessageKey, string>;
