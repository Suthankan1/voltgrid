/**
 * DRV-10 driver localization presentation policy.
 * Native-speaker / counsel legal sign-off stays UNVERIFIED.
 */

export type DriverLocale = "en" | "si" | "ta";

export const DRIVER_SUPPORTED_LOCALES: readonly DriverLocale[] = ["en", "si", "ta"] as const;
export const DRIVER_DEFAULT_LOCALE: DriverLocale = "en";
export const TRANSLATION_REVIEW_STATUS = "UNVERIFIED_BY_NATIVE_REVIEW" as const;

export type LocalizationStatusLike = {
  translationReviewStatus: string;
  nativeReviewClaimed: boolean;
  defaultLocale: string;
  supportedLocales: string[];
  catalogReadsAllowed: boolean;
};

export type LocalizationMessageLike = {
  key: string;
  text: string;
  locale: string;
};

export type LocalizationStatusInterpretation = {
  reviewStatus: typeof TRANSLATION_REVIEW_STATUS;
  nativeReviewClaimed: boolean;
  catalogReadsAllowed: boolean;
  defaultLocale: DriverLocale;
  supportedLocales: DriverLocale[];
  detail: string;
};

export function isDriverLocale(value: string | null | undefined): value is DriverLocale {
  return value === "en" || value === "si" || value === "ta";
}

/**
 * Resolve preferred locale without inventing unsupported tags.
 */
export function resolveDriverLocale(
  preference?: string | null,
  acceptLanguage?: string | null,
): DriverLocale {
  if (isDriverLocale(preference)) return preference;
  if (typeof preference === "string") {
    const primary = preference.trim().toLowerCase().split("-")[0];
    if (isDriverLocale(primary)) return primary;
  }
  let best = DRIVER_DEFAULT_LOCALE as DriverLocale;
  let bestQuality = 0;
  for (const range of (acceptLanguage ?? "").split(",")) {
    const [tag, weight] = range.trim().toLowerCase().split(";").map(value => value.trim());
    const primary = tag.split("-")[0];
    if (!isDriverLocale(primary)) continue;
    const match = weight?.match(/^q=(0(?:\.\d{0,3})?|1(?:\.0{0,3})?)$/);
    const quality = weight === undefined ? 1 : Number(match?.[1] ?? 0);
    if (quality > bestQuality) {
      best = primary;
      bestQuality = quality;
    }
  }
  return best;
}

export function mayClaimNativeReview(status?: LocalizationStatusLike | null): boolean {
  if (!status) return false;
  // Fail-closed: never claim native review from UI regardless of server echo.
  return false;
}

export function interpretLocalizationStatus(
  status: LocalizationStatusLike | null | undefined,
): LocalizationStatusInterpretation {
  if (!status) {
    return {
      reviewStatus: TRANSLATION_REVIEW_STATUS,
      nativeReviewClaimed: false,
      catalogReadsAllowed: false,
      defaultLocale: DRIVER_DEFAULT_LOCALE,
      supportedLocales: [...DRIVER_SUPPORTED_LOCALES],
      detail:
        "Localization status unavailable. Native-speaker review stays UNVERIFIED_BY_NATIVE_REVIEW.",
    };
  }

  const supported = status.supportedLocales
    .map((locale) => locale.toLowerCase().split("-")[0])
    .filter(isDriverLocale);
  const locales = supported.length > 0 ? supported : [...DRIVER_SUPPORTED_LOCALES];
  const defaultLocale = isDriverLocale(status.defaultLocale)
    ? status.defaultLocale
    : DRIVER_DEFAULT_LOCALE;

  return {
    reviewStatus: TRANSLATION_REVIEW_STATUS,
    nativeReviewClaimed: false,
    catalogReadsAllowed: status.catalogReadsAllowed === true,
    defaultLocale,
    supportedLocales: locales,
    detail: `Review ${TRANSLATION_REVIEW_STATUS}. Native claim withheld. Catalog reads ${
      status.catalogReadsAllowed ? "allowed" : "blocked"
    }; supported ${locales.join(",")}.`,
  };
}

export function interpretLocalizationCatalog(
  messages: LocalizationMessageLike[] | null | undefined,
  locale: DriverLocale,
): { count: number; locale: DriverLocale; detail: string } {
  if (!messages) {
    return {
      count: 0,
      locale,
      detail: `Catalog unavailable for ${locale}. Missing keys fall back to English labels in chrome.`,
    };
  }
  const forLocale = messages.filter((row) => row.locale === locale && row.key.trim() && row.text.trim());
  return {
    count: forLocale.length,
    locale,
    detail:
      forLocale.length === 0
        ? `No catalog messages for ${locale}. English fallback only — native review not claimed.`
        : `${forLocale.length} catalog message${forLocale.length === 1 ? "" : "s"} for ${locale}. Native review stays UNVERIFIED.`,
  };
}
