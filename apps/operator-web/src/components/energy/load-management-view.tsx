import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { LoadManagementPresentationModel } from "@/lib/load-management-model";

export interface LoadManagementViewProps {
  model: LoadManagementPresentationModel;
}

/**
 * ENR-01 load management chrome — dynamic SetChargingProfile stays DISABLED.
 */
export function LoadManagementView({ model }: LoadManagementViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Load management"
        description="Review static site import limits and EVSE allocations. Dynamic remote SetChargingProfile dispatch stays DISABLED."
      />

      <Alert variant="info" announce="none" title="Load management gates">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.dynamicControlMode}</span>.
        Static allocation: {String(model.gate.staticAllocationAllowed)}.
      </Alert>

      <section aria-label="Load management summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Import limit"
          value={
            model.importLimitAmps === null ? "—" : `${model.importLimitAmps} A`
          }
          description={
            model.availability === "needs-site"
              ? "Select a site with ?siteId="
              : model.importLimitStatus
                ? `${model.importLimitStatus} · ${model.phaseCount ?? "—"}φ`
                : "No active site import limit"
          }
        />
        <MetricCard
          label="Dynamic remote dispatch"
          value="Disabled"
          description="DynamicLoadControlMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load load management">
          {model.errorMessage ??
            "Load management data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-site" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Site required"
          description="Open this page with ?siteId=… to list the static import limit and allocations. Dynamic remote dispatch stays DISABLED."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No import limit published"
          description={`Station Service returned no active import limit for site ${model.siteId}. Static allocation may proceed when wired; dynamic dispatch stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Static load allocations" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Allocations · site {model.siteId}
          </h2>
          <dl className="flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)]">
            <div>
              <dt className="inline">Remaining: </dt>
              <dd className="inline font-mono">
                {model.remainingAmps === null ? "—" : `${model.remainingAmps} A`}
              </dd>
            </div>
            <div>
              <dt className="inline">Allocated total: </dt>
              <dd className="inline font-mono">
                {model.allocatedTotalAmps === null
                  ? "—"
                  : `${model.allocatedTotalAmps} A`}
              </dd>
            </div>
            <div>
              <dt className="inline">Source: </dt>
              <dd className="inline font-mono">{model.importLimitSource ?? "—"}</dd>
            </div>
          </dl>
          {model.allocations.length === 0 ? (
            <EmptyState
              headingAs="h3"
              kind="empty"
              title="No static allocations"
              description="Import limit is published with zero EVSE allocations. Dynamic remote dispatch stays DISABLED."
            />
          ) : (
            <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
              {model.allocations.map((item) => (
                <li key={item.id} className="px-4 py-4">
                  <div className="flex flex-wrap items-baseline justify-between gap-2">
                    <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                      {item.stationLabel}
                    </p>
                    <p className="font-mono text-[0.8125rem] text-[color:var(--vg-text-secondary)]">
                      {item.allocatedAmps} A
                    </p>
                  </div>
                  <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                    <div>
                      <dt className="inline">Allocation ID: </dt>
                      <dd className="inline font-mono">{item.id}</dd>
                    </div>
                    <div>
                      <dt className="inline">Created: </dt>
                      <dd className="inline font-mono">{item.createdAt}</dd>
                    </div>
                  </dl>
                </li>
              ))}
            </ul>
          )}
        </section>
      ) : null}
    </div>
  );
}
