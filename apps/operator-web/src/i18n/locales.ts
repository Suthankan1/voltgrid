/** Supported product locales for DRV-10. Default fallback is English. */
export const SUPPORTED_LOCALES = ["en", "si", "ta"] as const;

export type AppLocale = (typeof SUPPORTED_LOCALES)[number];

export const DEFAULT_LOCALE: AppLocale = "en";

export const LOCALE_LABELS: Record<AppLocale, string> = {
  en: "English",
  si: "සිංහල",
  ta: "தமிழ்",
};

export function isAppLocale(value: string | null | undefined): value is AppLocale {
  return value === "en" || value === "si" || value === "ta";
}
