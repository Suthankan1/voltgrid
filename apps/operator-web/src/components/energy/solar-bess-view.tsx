import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { SolarBessPresentationModel } from "@/lib/solar-bess-model";

export interface SolarBessViewProps {
  model: SolarBessPresentationModel;
}

/**
 * ENR-03 solar/BESS chrome — live inverter dispatch stays DISABLED.
 */
export function SolarBessView({ model }: SolarBessViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Solar / BESS"
        description="Review shadow optimization plans for a site. Live inverter and partner dispatch stay DISABLED."
      />

      <Alert variant="info" announce="none" title="Solar / BESS gates">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.dispatchMode}</span>.
        Shadow planning: {String(model.gate.shadowPlanningAllowed)}.
      </Alert>

      <section aria-label="Solar BESS summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Shadow plans"
          value={model.planCount}
          description={
            model.availability === "needs-site"
              ? "Select a site with ?siteId="
              : model.availability === "unavailable"
                ? "Solar/BESS plans could not be loaded"
                : "Active-organization site plans"
          }
        />
        <MetricCard
          label="Live inverter dispatch"
          value="Disabled"
          description="SolarBessDispatchMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load solar / BESS">
          {model.errorMessage ?? "Solar/BESS data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-site" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Site required"
          description="Open this page with ?siteId=… to list shadow optimization plans. Live inverter dispatch stays DISABLED."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No shadow plans"
          description={`Station Service returned no active plans for site ${model.siteId}. Shadow planning may proceed when wired; live dispatch stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Solar BESS shadow plans" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Plans · site {model.siteId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.plans.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.id}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    liveDispatchAuthorized={String(item.liveDispatchAuthorizedHonest)}
                    {item.respectsBounds ? "" : " · bounds risk"}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.rationale}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Snapshot: </dt>
                    <dd className="inline font-mono">{item.snapshotId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Battery target: </dt>
                    <dd className="inline font-mono">{item.targetBatteryLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Expected grid: </dt>
                    <dd className="inline font-mono">{item.expectedGridLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Live claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.liveDispatchAuthorizedClaim)} (treated as false)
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
