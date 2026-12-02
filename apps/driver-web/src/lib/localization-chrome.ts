import type { LocalizationSnapshot } from "./localization-api";
import {
  DRIVER_DEFAULT_LOCALE,
  TRANSLATION_REVIEW_STATUS,
  type DriverLocale,
} from "./localization-policy";

const LOCALE_LABELS: Record<DriverLocale, string> = {
  en: "English",
  si: "සිංහල",
  ta: "தமிழ்",
};

export type LocalizationChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  gateDetail: string;
  message: string | null;
  reviewStatus: typeof TRANSLATION_REVIEW_STATUS;
  nativeReviewClaimed: boolean;
  activeLocale: DriverLocale;
  activeLocaleLabel: string;
  supportedLocales: Array<{ id: DriverLocale; label: string }>;
  emptyTitle: string;
  emptyDescription: string;
  items: Array<{ key: string; text: string }>;
};

export function buildLocalizationChromeModel(
  snapshot: LocalizationSnapshot | null | undefined,
): LocalizationChromeModel {
  const locale = snapshot?.locale ?? DRIVER_DEFAULT_LOCALE;
  const supported = (snapshot?.statusInterpretation.supportedLocales ?? [
    "en",
    "si",
    "ta",
  ]).map((id) => ({ id, label: LOCALE_LABELS[id] }));

  const base = {
    title: "Language",
    reviewStatus: TRANSLATION_REVIEW_STATUS,
    nativeReviewClaimed: false,
    activeLocale: locale,
    activeLocaleLabel: LOCALE_LABELS[locale],
    supportedLocales: supported,
    emptyTitle: "No catalog messages",
    emptyDescription:
      "Catalog is empty for this locale. English chrome labels remain; native-speaker review is not claimed.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.statusInterpretation.detail ?? "Localization pending.",
      message: snapshot?.message ?? "Localization could not be loaded.",
      items: [],
    };
  }

  const items = snapshot.messages
    .filter((row) => row.locale === locale)
    .map((row) => ({ key: row.key, text: row.text }));

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${snapshot.statusInterpretation.detail} ${snapshot.catalogInterpretation.detail}`.trim(),
      message: null,
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: `${snapshot.statusInterpretation.detail} ${snapshot.catalogInterpretation.detail}`.trim(),
    message: null,
    items,
  };
}
