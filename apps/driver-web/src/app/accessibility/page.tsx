import { DriverShell } from "@/components/driver-shell";
import { getAccessibilitySurveySnapshot } from "@/lib/accessibility-survey-api";
import { buildAccessibilitySurveyChromeModel } from "@/lib/accessibility-survey-chrome";
import { getAuthHeaders, getSession } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function AccessibilityPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getAccessibilitySurveySnapshot({ organizationId, authHeaders });
  const model = buildAccessibilitySurveyChromeModel(snapshot);

  return (
    <DriverShell activePath="/accessibility">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Verified wheelchair-accessible sites only. Inference stays off; UNKNOWN is never treated as no.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Accessibility gates</strong>
        {model.gateDetail} Inference allowed: {String(model.inferenceAllowed)}. UNKNOWN ≠ NO:{" "}
        {String(model.unknownDistinctFromNo)}. Include stale: {String(model.includeStale)}.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load accessibility surveys</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Accessibility">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Verified accessible sites">
          {model.items.map((item) => (
            <li key={item.id}>
              <p style={{ margin: 0, fontWeight: 600 }}>{item.siteId}</p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.id}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.wheelchairLabel}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Parking {item.accessibleParking} · Approach {item.approachPath}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Survey {item.surveyAt} · {item.source} · {item.staleLabel}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                UNKNOWN treated as no: {String(item.unknownTreatedAsNo)} · Inference claimed:{" "}
                {String(item.inferenceClaimed)}
              </p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
