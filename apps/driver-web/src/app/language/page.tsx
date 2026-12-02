import { headers } from "next/headers";
import { getAuthHeaders, getSession } from "@/lib/auth";
import { DriverShell } from "@/components/driver-shell";
import { getDriverLocalization } from "@/lib/localization-api";
import { buildLocalizationChromeModel } from "@/lib/localization-chrome";

export const dynamic = "force-dynamic";

export default async function LanguagePage({
  searchParams,
}: {
  searchParams?: Promise<{ locale?: string }>;
}) {
  const params = searchParams ? await searchParams : {};
  const headerStore = await headers();
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getDriverLocalization({
    organizationId,
    preferredLocale: params.locale ?? null,
    acceptLanguage: headerStore.get("accept-language"),
    authHeaders,
  });
  const model = buildLocalizationChromeModel(snapshot);

  return (
    <DriverShell activePath="/language">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Driver locale preference for en / si / ta. Native-speaker review stays unverified.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Localization gates</strong>
        {model.gateDetail} Review: {model.reviewStatus}. Native claimed:{" "}
        {String(model.nativeReviewClaimed)}. Active: {model.activeLocaleLabel}.
      </div>

      <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Supported locales">
        <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Supported locales</h2>
        <ul className="drv-list" style={{ marginTop: "0.75rem" }}>
          {model.supportedLocales.map((locale) => (
            <li key={locale.id}>
              <a href={`/language?locale=${locale.id}`} style={{ fontWeight: 600 }}>
                {locale.label}
              </a>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {locale.id}
                {locale.id === model.activeLocale ? " · active" : ""}
              </p>
            </li>
          ))}
        </ul>
      </section>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load localization</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Catalog messages">
          {model.items.map((item) => (
            <li key={item.key}>
              <p className="drv-mono drv-muted" style={{ margin: 0 }}>
                {item.key}
              </p>
              <p style={{ margin: "0.35rem 0 0", fontWeight: 600 }}>{item.text}</p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
