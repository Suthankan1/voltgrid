import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { CorporateAllowancePresentationModel } from "@/lib/corporate-allowance-model";

export interface CorporateAllowanceViewProps {
  model: CorporateAllowancePresentationModel;
}

/**
 * FLT-02 corporate allowance chrome — provider settlement stays DISABLED.
 */
export function CorporateAllowanceView({ model }: CorporateAllowanceViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Corporate allowances"
        description="Review fleet allowance rules for local budget controls."
      />

      <Alert variant="info" announce="none" title="Settlement gates">
        {model.gate.detail} Reported settlement mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.settlementMode}</span>.
        Settlement enabled: {String(model.gate.settlementEnabled)}.
      </Alert>

      <section aria-label="Allowance summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Rules"
          value={model.ruleCount}
          description={
            model.availability === "needs-fleet"
              ? "Select a fleet with ?fleetId="
              : model.availability === "unavailable"
                ? "Allowance rules could not be loaded"
                : "Active-organization fleet allowance rules"
          }
        />
        <MetricCard
          label="Provider settlement"
          value="Disabled"
          description="AllowanceSettlementMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load allowances">
          {model.errorMessage ??
            "Corporate allowance data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-fleet" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Fleet required"
          description="Open this page with ?fleetId=… to list allowance rules. Provider payout and corporate billing agreements stay DISABLED."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No allowance rules"
          description={`Station Service returned no rules for fleet ${model.fleetId}. Local ledger mutations stay available only when wired; settlement stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Allowance rules" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Rules · fleet {model.fleetId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    v{item.version} · {item.status}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.scopeLabel}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Rule ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Budget: </dt>
                    <dd className="inline font-mono">{item.budgetLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Period: </dt>
                    <dd className="inline font-mono">{item.periodLabel}</dd>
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
