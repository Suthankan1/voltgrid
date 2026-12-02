import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { SettlementExportPresentationModel } from "@/lib/settlement-export-model";

export interface SettlementExportViewProps {
  model: SettlementExportPresentationModel;
}

/**
 * ADM-05 settlement export chrome — RoamingExportMode stays DISABLED.
 */
export function SettlementExportView({ model }: SettlementExportViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Settlement export"
        description="Bounded settlement export gates for the active organization. Roaming partner exports stay DISABLED; missing revenue is never invented."
      />

      <Alert variant="info" announce="none" title="Roaming export gate">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.roamingModeLabel}</span>.
      </Alert>

      <section aria-label="Settlement export summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Roaming partner export"
          value="Disabled"
          description="RoamingExportMode stays DISABLED"
        />
        <MetricCard
          label="Max export rows"
          value={model.maxExportRows}
          description={
            model.availability === "unavailable"
              ? "Status could not be loaded"
              : "Bounded CSV export row cap"
          }
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load settlement export status">
          {model.errorMessage ??
            "Settlement export status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Allowed settlement scopes" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Export scopes
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.scopes.map((scope) => (
              <li key={scope} className="px-4 py-4">
                <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                  {scope}
                </p>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  Totals come only from caller-supplied ledger lines. ROAMING_PARTNER create/export
                  stays rejected while RoamingExportMode is DISABLED.
                </p>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
