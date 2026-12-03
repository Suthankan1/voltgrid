import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { FraudRiskPresentationModel } from "@/lib/fraud-risk-model";

export interface FraudRiskQueueViewProps {
  model: FraudRiskPresentationModel;
  limited: boolean;
  continued: boolean;
}

function formatLabel(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * ADM-04 fraud/risk review queue — automatic adverse actions stay DISABLED.
 */
export function FraudRiskQueueView({ model, limited, continued }: FraudRiskQueueViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Risk review"
        description="Flags awaiting human review for the active organization, oldest first."
      />

      <Alert variant="info" announce="none" title="Adverse action gate">
        {model.riskGate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.riskGate.adverseModeLabel}
        </span>
        .
      </Alert>

      {limited && (
        <Alert variant="info" announce="polite" title="Limited risk queue">
          Pagination is unavailable. This list shows up to 50 of the oldest queued flags.
        </Alert>
      )}

      <section aria-label="Risk queue summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Queued on this page"
          value={model.queuedCount}
          description={
            model.availability === "unavailable"
              ? "Risk queue could not be loaded"
              : "Flags awaiting manual review"
          }
        />
        <MetricCard
          label="Automatic adverse actions"
          value="Disabled"
          description="AdverseActionMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load risk queue">
          {model.errorMessage ??
            "Fraud risk queue could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title={continued ? "No more flags on this page" : "No fraud risk flags"}
          description={continued ? "Return to an earlier page to see older flags." : "Operations Service returned no flags awaiting review for this organization."}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Fraud risk flag list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Queue
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {formatLabel(item.signalType)}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.reviewStatus)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.explanation}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Subject: </dt>
                    <dd className="inline font-mono">
                      {item.subjectType}/{item.subjectId}
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Operation: </dt>
                    <dd className="inline font-mono">{item.operationRef}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  <div>
                    <dt className="inline">Evidence: </dt>
                    <dd className="inline font-mono">{item.evidenceRedacted}</dd>
                  </div>
                  {!item.adverseActionClaimHonest ? (
                    <div>
                      <dt className="sr-only">Adverse action claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Adverse action claim withheld (DISABLED)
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
