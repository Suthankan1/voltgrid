import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { HostPortalPresentationModel } from "@/lib/host-portal-model";

export interface HostPortalViewProps {
  model: HostPortalPresentationModel;
}

/**
 * HOST-01 host portal chrome — finance DISABLED; uptime never invented.
 */
export function HostPortalView({ model }: HostPortalViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Host-owned sites"
        description="Review assignment-scoped host sites. Finance views stay disabled; uptime percentages are never invented."
      />

      <Alert variant="info" announce="none" title="Finance and uptime gates">
        {model.gate.detail} Pilot mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.pilotMode}</span>.
        Finance mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.financeViewMode}</span>.
        Finance views: {String(model.gate.financeViewsEnabled)}. Uptime claims:{" "}
        {String(model.gate.uptimeClaimAllowed)}.
      </Alert>

      <section aria-label="Host portal summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Assigned sites"
          value={model.siteCount}
          description={
            model.availability === "unavailable"
              ? "Host-owned sites could not be loaded"
              : "Organization sites scoped to host assignments"
          }
        />
        <MetricCard
          label="Finance views"
          value="Disabled"
          description="HOST_FINANCE_DISABLED — no revenue or settlement chrome"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load host portal">
          {model.errorMessage ?? "Host portal data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No assigned host sites"
          description="Station Service returned no host-owned sites for this organization. Finance views stay DISABLED; uptime percentages are never invented."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Host-owned sites" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Assigned sites
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.siteId} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.siteName}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.freshness} · uptimeClaim=
                    {String(item.uptimeClaimAllowedHonest)}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Site ID: </dt>
                    <dd className="inline font-mono">{item.siteId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Stations: </dt>
                    <dd className="inline font-mono">{item.stationCount}</dd>
                  </div>
                  <div>
                    <dt className="inline">Online: </dt>
                    <dd className="inline font-mono">{item.onlineStationCount}</dd>
                  </div>
                  <div>
                    <dt className="inline">Observed: </dt>
                    <dd className="inline font-mono">{item.observedAt}</dd>
                  </div>
                  <div>
                    <dt className="inline">Uptime claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.uptimeClaimAllowedClaim)} (treated as false)
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Note: </dt>
                    <dd className="inline">{item.note}</dd>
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
