import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { SlaAnalyticsPresentationModel } from "@/lib/sla-analytics-model";

export interface SlaAnalyticsViewProps {
  model: SlaAnalyticsPresentationModel;
  limited: boolean;
  continued: boolean;
}

function formatMetricType(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * OPS-04 SLA analytics dashboard — public uptime claims stay DISABLED.
 */
export function SlaAnalyticsView({ model, limited, continued }: SlaAnalyticsViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="SLA analytics"
        description="Internal metrics for the active organization, earliest computation first. A recomputed metric can appear again on a later page."
      />

      <Alert variant="info" announce="none" title="Public uptime claim gate">
        {model.claimGate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.claimGate.claimModeLabel}</span>.
      </Alert>

      {limited && (
        <Alert variant="info" announce="polite" title="Limited SLA metric list">
          Pagination is unavailable. This list shows up to 50 of the earliest computations.
        </Alert>
      )}

      <section aria-label="SLA analytics summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Metric snapshots on this page"
          value={model.metricCount}
          description={
            model.availability === "unavailable"
              ? "SLA analytics could not be loaded"
              : "Computed snapshots in this list"
          }
        />
        <MetricCard
          label="Public uptime claims"
          value="Disabled"
          description="PublicUptimeClaimMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load SLA analytics">
          {model.errorMessage ?? "SLA analytics could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title={continued ? "No more metrics on this page" : "No SLA metric snapshots"}
          description={continued ? "Return to an earlier page to see previous computations." : "Operations Service returned no internal metrics for this organization."}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="SLA metric snapshot list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Snapshots
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {formatMetricType(item.metricType)}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.insufficientData ? "Insufficient data" : "Computed"}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Window: </dt>
                    <dd className="inline font-mono">{item.windowId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Ratio: </dt>
                    <dd className="inline font-mono">
                      {item.ratioBps === null ? "n/a" : `${item.ratioBps} bps`} ({item.numerator}/
                      {item.denominator})
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Samples: </dt>
                    <dd className="inline font-mono">{item.sampleSize}</dd>
                  </div>
                  <div>
                    <dt className="inline">Computed: </dt>
                    <dd className="inline font-mono">{item.computedAt}</dd>
                  </div>
                  <div>
                    <dt className="inline">Provenance: </dt>
                    <dd className="inline font-mono">{item.provenance}</dd>
                  </div>
                  {!item.publicClaimHonest || item.mayPublishPublicClaim ? (
                    <div>
                      <dt className="sr-only">Public claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Public uptime claim withheld (DISABLED)
                      </dd>
                    </div>
                  ) : null}
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
