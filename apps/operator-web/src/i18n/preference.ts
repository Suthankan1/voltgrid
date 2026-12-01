import { DEFAULT_LOCALE, isAppLocale, type AppLocale } from "./locales";

/**
 * Resolve locale from explicit preference, then Accept-Language style tags, then English.
 * Never invent unsupported locales.
 */
export function resolveLocale(
  preference?: string | null,
  acceptLanguage?: string | null
): AppLocale {
  if (isAppLocale(preference)) {
    return preference;
  }
  if (preference) {
    const normalized = preference.toLowerCase().split("-")[0];
    if (isAppLocale(normalized)) {
      return normalized;
    }
  }
  if (acceptLanguage) {
    for (const part of acceptLanguage.split(",")) {
      const tag = part.trim().split(";")[0]?.toLowerCase();
      if (!tag) continue;
      const primary = tag.split("-")[0];
      if (isAppLocale(primary)) {
        return primary;
      }
    }
  }
  return DEFAULT_LOCALE;
}
