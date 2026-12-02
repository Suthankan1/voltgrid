import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { SmartChargingPresentationModel } from "@/lib/smart-charging-model";

export interface SmartChargingViewProps {
  model: SmartChargingPresentationModel;
}

/**
 * ENR-02 smart charging chrome — live SetChargingProfile dispatch stays DISABLED.
 */
export function SmartChargingView({ model }: SmartChargingViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Smart charging"
        description="Review planned site schedules. Live profile dispatch stays disabled; readiness is never guaranteed."
      />

      <Alert variant="info" announce="none" title="Dispatch gates">
        {model.gate.detail} Reported dispatch mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.dispatchMode}</span>.
        Live dispatch: {String(model.gate.liveProfileDispatchAllowed)}. Readiness guarantee:{" "}
        {String(model.gate.readinessGuaranteeAllowed)}. Planning allowed:{" "}
        {String(model.gate.schedulePlanningAllowed)}.
      </Alert>

      <section aria-label="Smart charging summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Schedules"
          value={model.scheduleCount}
          description={
            model.availability === "needs-site"
              ? "Select a site with ?siteId="
              : model.availability === "unavailable"
                ? "Smart charging schedules could not be loaded"
                : "Active-organization site schedules"
          }
        />
        <MetricCard
          label="Live profile dispatch"
          value="Disabled"
          description="SmartChargingDispatchMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load smart charging">
          {model.errorMessage ??
            "Smart charging data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-site" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Site required"
          description="Open this page with ?siteId=… to list smart charging schedules. Live SetChargingProfile dispatch stays DISABLED; readiness stays unguaranteed."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No smart charging schedules"
          description={`Station Service returned no schedules for site ${model.siteId}. Planning stays available only when wired; live dispatch stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Smart charging schedules" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Schedules · site {model.siteId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.stationLabel}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    readinessGuaranteed={String(item.readinessGuaranteedHonest)}
                    {item.withinLimit ? "" : " · over limit"}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.feasibilityNote}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Schedule ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Departure: </dt>
                    <dd className="inline font-mono">{item.departureAt}</dd>
                  </div>
                  <div>
                    <dt className="inline">Energy: </dt>
                    <dd className="inline font-mono">{item.energyLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Amps: </dt>
                    <dd className="inline font-mono">{item.ampsLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Readiness claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.readinessGuaranteedClaim)} (treated as false)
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
