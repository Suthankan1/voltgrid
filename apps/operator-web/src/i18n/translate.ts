import { catalogFor } from "./catalog";
import { DEFAULT_LOCALE, type AppLocale } from "./locales";
import type { MessageKey } from "./message-keys";

export type TranslateResult = {
  text: string;
  localeUsed: AppLocale;
  fellBackToDefault: boolean;
};

/**
 * Translate a critical key with English fallback when the preferred locale string is blank.
 */
export function translate(
  locale: AppLocale,
  key: MessageKey,
  params?: Record<string, string | number>
): TranslateResult {
  const preferred = catalogFor(locale)[key]?.trim();
  let text = preferred;
  let localeUsed: AppLocale = locale;
  let fellBackToDefault = false;

  if (!text) {
    text = catalogFor(DEFAULT_LOCALE)[key];
    localeUsed = DEFAULT_LOCALE;
    fellBackToDefault = locale !== DEFAULT_LOCALE;
  }

  if (params) {
    for (const [name, value] of Object.entries(params)) {
      text = text.replaceAll(`{${name}}`, String(value));
    }
  }

  return { text, localeUsed, fellBackToDefault };
}

export function t(
  locale: AppLocale,
  key: MessageKey,
  params?: Record<string, string | number>
): string {
  return translate(locale, key, params).text;
}
