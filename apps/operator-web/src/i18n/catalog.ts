import type { AppLocale } from "./locales";
import { MESSAGE_KEYS, type MessageCatalog, type MessageKey } from "./message-keys";
import { enMessages } from "./messages/en";
import { siMessages } from "./messages/si";
import { taMessages } from "./messages/ta";

const CATALOGS: Record<AppLocale, MessageCatalog> = {
  en: enMessages,
  si: siMessages,
  ta: taMessages,
};

/** Translation review gate — catalogs must not be treated as counsel/native-approved. */
export const TRANSLATION_REVIEW_STATUS = "UNVERIFIED_BY_NATIVE_REVIEW" as const;

export function catalogFor(locale: AppLocale): MessageCatalog {
  return CATALOGS[locale];
}

export function missingKeys(locale: AppLocale): MessageKey[] {
  const catalog = catalogFor(locale);
  return MESSAGE_KEYS.filter((key) => {
    const value = catalog[key];
    return typeof value !== "string" || value.trim().length === 0;
  });
}

export function assertCatalogComplete(locale: AppLocale): void {
  const missing = missingKeys(locale);
  if (missing.length > 0) {
    throw new Error(`Locale ${locale} missing keys: ${missing.join(", ")}`);
  }
}
