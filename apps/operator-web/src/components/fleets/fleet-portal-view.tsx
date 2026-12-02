import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { FleetPortalPresentationModel } from "@/lib/fleet-portal-model";

export interface FleetPortalViewProps {
  model: FleetPortalPresentationModel;
}

/**
 * FLT-01 fleet/depot portal — finance views and invented readiness stay DISABLED.
 */
export function FleetPortalView({ model }: FleetPortalViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Fleets"
        description="Review organization fleets for depot pilot triage."
      />

      <Alert variant="info" announce="none" title="Finance and readiness gates">
        {model.portalGate.detail} Reported finance mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.portalGate.financeModeLabel}
        </span>
        .
      </Alert>

      <section aria-label="Fleet portal summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Fleets"
          value={model.fleetCount}
          description={
            model.availability === "unavailable"
              ? "Fleet portal could not be loaded"
              : "Active organization fleet registry"
          }
        />
        <MetricCard
          label="Finance views"
          value="Disabled"
          description="FleetFinanceViewMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load fleets">
          {model.errorMessage ??
            "Fleet portal data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No fleets registered"
          description="Station Service returned an empty fleet list for this organization. Corporate billing agreements and finance exports stay DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Fleet list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Registry
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.name}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.status}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Fleet ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Updated: </dt>
                    <dd className="inline font-mono">{item.updatedAt}</dd>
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
