import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { RoamingSettlementPresentationModel } from "@/lib/roaming-settlement-model";

export interface RoamingSettlementViewProps {
  model: RoamingSettlementPresentationModel;
}

function formatLabel(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * INT-02 roaming settlement chrome — live partner settlement/export stays DISABLED.
 */
export function RoamingSettlementView({ model }: RoamingSettlementViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Roaming settlement"
        description="Sandbox CDR reconcile records for the active organization. Live partner settlement and payout stay DISABLED."
      />

      <Alert variant="info" announce="none" title="Roaming settlement gates">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.settlementModeLabel}</span>.
      </Alert>

      <section aria-label="Roaming settlement summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Live partner settlement"
          value="Disabled"
          description="RoamingSettlementMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox reconcile"
          value={model.sandboxReconcileAllowed ? "Allowed" : "Blocked"}
          description="Does not authorize live payout"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load roaming settlement">
          {model.errorMessage ?? "Roaming settlement could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No sandbox reconcile records"
          description="Station Service returned an empty CDR reconcile list. Live partner settlement stays DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Sandbox CDR reconcile list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox reconciles
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.cdrId}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.status)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.note}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Partner: </dt>
                    <dd className="inline font-mono">{item.partnerPartyId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Tariff: </dt>
                    <dd className="inline font-mono">{item.tariffVersionId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Expected LKR: </dt>
                    <dd className="inline font-mono">{item.expectedAmountLkr}</dd>
                  </div>
                  <div>
                    <dt className="inline">Partner LKR: </dt>
                    <dd className="inline font-mono">{item.partnerAmountLkr}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.liveClaimHonest ? (
                    <div>
                      <dt className="sr-only">Live settlement claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Live settlement claim withheld (DISABLED)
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
