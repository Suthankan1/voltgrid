import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { ReimbursementPresentationModel } from "@/lib/reimbursement-model";

export interface ReimbursementViewProps {
  model: ReimbursementPresentationModel;
}

/**
 * FLT-03 reimbursement chrome — bank/payroll payout stays DISABLED.
 */
export function ReimbursementView({ model }: ReimbursementViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Fleet reimbursements"
        description="Review home/public/depot reimbursement claims for accounting export."
      />

      <Alert variant="info" announce="none" title="Payout gates">
        {model.gate.detail} Reported payout mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.payoutMode}</span>.
        Payout enabled: {String(model.gate.payoutEnabled)}. Accounting export allowed:{" "}
        {String(model.gate.accountingExportAllowed)}.
      </Alert>

      <section aria-label="Reimbursement summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Claims"
          value={model.claimCount}
          description={
            model.availability === "needs-fleet"
              ? "Select a fleet with ?fleetId="
              : model.availability === "unavailable"
                ? "Reimbursement claims could not be loaded"
                : "Active-organization fleet reimbursement claims"
          }
        />
        <MetricCard
          label="Bank / payroll payout"
          value="Disabled"
          description="ReimbursementPayoutMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load reimbursements">
          {model.errorMessage ??
            "Reimbursement data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-fleet" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Fleet required"
          description="Open this page with ?fleetId=… to list reimbursement claims. Bank/payroll payout stays DISABLED; accounting export is the only settlement path."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No reimbursement claims"
          description={`Station Service returned no claims for fleet ${model.fleetId}. Review/approve/export stay available only when wired; payout stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Reimbursement claims" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Claims · fleet {model.fleetId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.chargingType}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    payoutApplied={String(item.payoutApplied)}
                    {item.exportEligible ? " · export eligible" : ""}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Claim ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Driver: </dt>
                    <dd className="inline font-mono">{item.driverSubjectId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Energy: </dt>
                    <dd className="inline font-mono">{item.energyLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Claimed: </dt>
                    <dd className="inline font-mono">{item.claimedLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Approved: </dt>
                    <dd className="inline font-mono">{item.approvedLabel}</dd>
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
