import {
  interpretLocalizationCatalog,
  interpretLocalizationStatus,
  resolveDriverLocale,
  type DriverLocale,
  type LocalizationMessageLike,
  type LocalizationStatusLike,
} from "./localization-policy";

export type LocalizationSnapshot =
  | {
      state: "live";
      locale: DriverLocale;
      status: LocalizationStatusLike;
      messages: LocalizationMessageLike[];
      statusInterpretation: ReturnType<typeof interpretLocalizationStatus>;
      catalogInterpretation: ReturnType<typeof interpretLocalizationCatalog>;
    }
  | {
      state: "unavailable";
      locale: DriverLocale;
      message: string;
      statusInterpretation: ReturnType<typeof interpretLocalizationStatus>;
      catalogInterpretation: ReturnType<typeof interpretLocalizationCatalog>;
    };

const LOCALIZATION_QUERY = `
  query DriverLocalization($organizationId: ID!, $locale: String!) {
    localizationStatus(organizationId: $organizationId) {
      translationReviewStatus
      nativeReviewClaimed
      defaultLocale
      supportedLocales
      catalogReadsAllowed
    }
    localizationCatalog(organizationId: $organizationId, locale: $locale) {
      key
      text
      locale
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function parseStatus(value: unknown): LocalizationStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.translationReviewStatus !== "string" ||
    typeof node.nativeReviewClaimed !== "boolean" ||
    typeof node.defaultLocale !== "string" ||
    !Array.isArray(node.supportedLocales) ||
    typeof node.catalogReadsAllowed !== "boolean" ||
    !node.supportedLocales.every((item) => typeof item === "string")
  ) {
    return null;
  }
  return {
    translationReviewStatus: node.translationReviewStatus,
    nativeReviewClaimed: node.nativeReviewClaimed,
    defaultLocale: node.defaultLocale,
    supportedLocales: node.supportedLocales as string[],
    catalogReadsAllowed: node.catalogReadsAllowed,
  };
}

function parseMessage(value: unknown): LocalizationMessageLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.key !== "string" ||
    typeof node.text !== "string" ||
    typeof node.locale !== "string" ||
    !node.key.trim() ||
    !node.text.trim()
  ) {
    return null;
  }
  return { key: node.key, text: node.text, locale: node.locale };
}

export async function getDriverLocalization(input?: {
  organizationId?: string | null;
  preferredLocale?: string | null;
  acceptLanguage?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<LocalizationSnapshot> {
  const locale = resolveDriverLocale(input?.preferredLocale, input?.acceptLanguage);
  const emptyStatus = interpretLocalizationStatus(null);
  const emptyCatalog = interpretLocalizationCatalog(null, locale);
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      locale,
      message: "Organization is required for localization status.",
      statusInterpretation: emptyStatus,
      catalogInterpretation: emptyCatalog,
    };
  }

  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      locale,
      message: "Station API is not configured.",
      statusInterpretation: emptyStatus,
      catalogInterpretation: emptyCatalog,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify({
        query: LOCALIZATION_QUERY,
        variables: { organizationId, locale },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        locale,
        message: `Station API returned HTTP ${response.status}.`,
        statusInterpretation: emptyStatus,
        catalogInterpretation: emptyCatalog,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        localizationStatus?: unknown;
        localizationCatalog?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.localizationStatus) {
      return {
        state: "unavailable",
        locale,
        message: "Localization status could not be loaded.",
        statusInterpretation: emptyStatus,
        catalogInterpretation: emptyCatalog,
      };
    }

    const status = parseStatus(payload.data.localizationStatus);
    if (!status) {
      return {
        state: "unavailable",
        locale,
        message: "Localization status payload was malformed.",
        statusInterpretation: emptyStatus,
        catalogInterpretation: emptyCatalog,
      };
    }

    const rawCatalog = payload.data.localizationCatalog;
    if (!status.catalogReadsAllowed || !Array.isArray(rawCatalog)) {
      return {
        state: "unavailable",
        locale,
        message: status.catalogReadsAllowed ? "Localization catalog was unavailable." : "Catalog reads are disabled.",
        statusInterpretation: interpretLocalizationStatus(status),
        catalogInterpretation: emptyCatalog,
      };
    }
    const messages = rawCatalog
      .map(parseMessage)
      .filter((row): row is LocalizationMessageLike => row !== null);
    if (messages.length !== rawCatalog.length) {
      return {
        state: "unavailable",
        locale,
        message: "Localization catalog payload was malformed.",
        statusInterpretation: emptyStatus,
        catalogInterpretation: emptyCatalog,
      };
    }

    return {
      state: "live",
      locale,
      status,
      messages,
      statusInterpretation: interpretLocalizationStatus(status),
      catalogInterpretation: interpretLocalizationCatalog(messages, locale),
    };
  } catch {
    return {
      state: "unavailable",
      locale,
      message: "Localization request failed.",
      statusInterpretation: emptyStatus,
      catalogInterpretation: emptyCatalog,
    };
  }
}
