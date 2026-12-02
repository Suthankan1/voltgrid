import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { CommissioningPresentationModel } from "@/lib/commissioning-model";

export interface CommissioningViewProps {
  model: CommissioningPresentationModel;
}

function formatLabel(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * HOST-02 commissioning chrome — CommercialActivationGate stays unwired.
 */
export function CommissioningView({ model }: CommissioningViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Commissioning"
        description="Site commissioning activation and case history. Commercial activation stays unwired; no physical installation claims."
      />

      <Alert variant="info" announce="none" title="Commercial activation gate">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.commercialModeLabel}</span>.
      </Alert>

      <section aria-label="Commissioning summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Activation"
          value={
            model.activationAllowed === null
              ? "—"
              : model.activationAllowed
                ? "Allowed"
                : "Blocked"
          }
          description={
            model.reasonCode ? `Reason ${model.reasonCode}` : "Decision pending configuration"
          }
        />
        <MetricCard
          label="CommercialActivationGate"
          value="Unwired"
          description="Partner/payment enablement stays withheld"
        />
      </section>

      {model.availability === "unconfigured" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Commissioning site not configured"
          description={
            model.errorMessage ??
            "Set OPERATOR_SITE_ID (and optional COMMISSIONING_CASE_KEY) with an active organization."
          }
        />
      ) : null}

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load commissioning">
          {model.errorMessage ?? "Commissioning status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" || model.availability === "empty-history" ? (
        <section aria-label="Activation detail" className="space-y-2">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Activation decision
          </h2>
          <p className="font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
            Site <span className="font-mono">{model.siteId}</span>
            {model.activationDetail ? ` — ${model.activationDetail}` : null}
          </p>
        </section>
      ) : null}

      {model.availability === "empty-history" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No commissioning case versions"
          description={`No history for case key ${model.caseKey}. CommercialActivationGate stays unwired.`}
        />
      ) : null}

      {model.availability === "live" && model.history.length > 0 ? (
        <section aria-label="Commissioning case history" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Case history
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.history.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.caseKey} · v{item.version}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.status)}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Checklist: </dt>
                    <dd className="inline font-mono">{item.checklistVersion}</dd>
                  </div>
                  <div>
                    <dt className="inline">Technician: </dt>
                    <dd className="inline font-mono">{item.technicianUserId}</dd>
                  </div>
                  {item.reviewerUserId ? (
                    <div>
                      <dt className="inline">Reviewer: </dt>
                      <dd className="inline font-mono">{item.reviewerUserId}</dd>
                    </div>
                  ) : null}
                  {item.capacityKw !== null ? (
                    <div>
                      <dt className="inline">Capacity kW: </dt>
                      <dd className="inline font-mono">{item.capacityKw}</dd>
                    </div>
                  ) : null}
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.commercialClaimHonest ? (
                    <div>
                      <dt className="sr-only">Commercial claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Commercial activation claim withheld (UNWIRED)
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
