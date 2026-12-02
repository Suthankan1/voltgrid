import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { PredictiveMaintenancePresentationModel } from "@/lib/predictive-maintenance-model";

export interface PredictiveMaintenanceViewProps {
  model: PredictiveMaintenancePresentationModel;
  limited: boolean;
  continued: boolean;
}

function formatLabel(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * OPS-06 predictive maintenance shadow queue — automated shutdown stays DISABLED.
 */
export function PredictiveMaintenanceView({ model, limited, continued }: PredictiveMaintenanceViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Maintenance anomalies"
        description="Shadow alerts for the active organization, oldest first. Automated equipment shutdown stays disabled."
      />

      <Alert variant="info" announce="none" title="Predictive maintenance gates">
        {model.gate.detail} Shutdown mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.shutdownModeLabel}</span>. Alert
        mode: <span className="font-mono text-[0.8125rem]">{model.gate.alertModeLabel}</span>.
      </Alert>

      {limited && (
        <Alert variant="info" announce="polite" title="Limited maintenance alert list">
          Pagination is unavailable. This list shows up to 50 of the oldest alerts.
        </Alert>
      )}

      <section aria-label="Maintenance anomaly summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Pending review on this page"
          value={model.pendingCount}
          description={
            model.availability === "unavailable"
              ? "Anomaly alerts could not be loaded"
              : "Shadow alerts awaiting human review"
          }
        />
        <MetricCard
          label="Automated shutdown"
          value="Disabled"
          description="AutomatedShutdownMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load anomaly alerts">
          {model.errorMessage ??
            "Maintenance anomaly alerts could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title={continued ? "No more alerts on this page" : "No maintenance anomaly alerts"}
          description={continued ? "Return to an earlier page to see older alerts." : "Operations Service returned no shadow alerts for this organization."}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Maintenance anomaly alert list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Shadow alerts
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.ruleCode} · {formatLabel(item.severity)}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.reviewStatus)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.evidence}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Station: </dt>
                    <dd className="inline font-mono">{item.stationId}</dd>
                  </div>
                  {item.evseId !== null ? (
                    <div>
                      <dt className="inline">EVSE: </dt>
                      <dd className="inline font-mono">{item.evseId}</dd>
                    </div>
                  ) : null}
                  <div>
                    <dt className="inline">Samples: </dt>
                    <dd className="inline font-mono">{item.sampleSize}</dd>
                  </div>
                  <div>
                    <dt className="inline">Mode: </dt>
                    <dd className="inline font-mono">{item.mode}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.shutdownClaimHonest || !item.alertModeHonest ? (
                    <div>
                      <dt className="sr-only">Gate claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Shutdown/prediction claim withheld (DISABLED / SHADOW)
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
