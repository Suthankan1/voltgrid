import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { V2gPresentationModel } from "@/lib/v2g-model";

export interface V2gViewProps {
  model: V2gPresentationModel;
}

/**
 * ENR-04 V2G / demand-response chrome — grid export stays DISABLED.
 */
export function V2gView({ model }: V2gViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="V2G / demand response"
        description="Review opt-in enrollments. Grid export and bidirectional dispatch stay disabled."
      />

      <Alert variant="info" announce="none" title="Activation gates">
        {model.gate.detail} Reported activation mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.activationMode}</span>.
        Grid export: {String(model.gate.gridExportAllowed)}. Bidirectional dispatch:{" "}
        {String(model.gate.bidirectionalDispatchAllowed)}. Opt-in recording:{" "}
        {String(model.gate.optInRecordingAllowed)}.
      </Alert>

      <section aria-label="V2G summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Enrollments"
          value={model.enrollmentCount}
          description={
            model.availability === "needs-site"
              ? "Select a site with ?siteId="
              : model.availability === "unavailable"
                ? "V2G enrollments could not be loaded"
                : "Active-organization site enrollments"
          }
        />
        <MetricCard
          label="Grid export"
          value="Disabled"
          description="V2gActivationMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load V2G">
          {model.errorMessage ?? "V2G data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-site" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Site required"
          description="Open this page with ?siteId=… to list V2G program enrollments. Grid export and bidirectional dispatch stay DISABLED."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No V2G enrollments"
          description={`Station Service returned no enrollments for site ${model.siteId}. Opt-in recording may proceed when wired; grid export stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="V2G enrollments" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Enrollments · site {model.siteId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.stationLabel}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    gridExportAuthorized={String(item.gridExportAuthorizedHonest)}
                    {item.withinLimit ? "" : " · over limit"}
                    {item.eligible ? "" : " · ineligible"}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.rationale}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Enrollment ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Vehicle: </dt>
                    <dd className="inline font-mono">{item.vehicleId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Program: </dt>
                    <dd className="inline font-mono">{item.utilityProgramId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Export: </dt>
                    <dd className="inline font-mono">{item.exportLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Export claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.gridExportAuthorizedClaim)} (treated as false)
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
