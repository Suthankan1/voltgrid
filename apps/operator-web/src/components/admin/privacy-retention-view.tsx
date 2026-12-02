import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { PrivacyRetentionPresentationModel } from "@/lib/privacy-retention-model";

export interface PrivacyRetentionViewProps {
  model: PrivacyRetentionPresentationModel;
}

/**
 * ADM-02 privacy retention chrome — counsel UNVERIFIED; purge DISABLED.
 */
export function PrivacyRetentionView({ model }: PrivacyRetentionViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Privacy retention"
        description="Review counsel-unverified retention posture and count-only outbox dry-runs. Destructive personal-data purge stays disabled."
      />

      <Alert variant="info" announce="none" title="Counsel and purge gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.gate.counselVerificationMode}
        </span>
        . Destructive purge: {String(model.gate.destructivePersonalDataPurgeAllowed)}.
        Dry-run allowed: {String(model.gate.dryRunAllowed)}. Inventory documented:{" "}
        {String(model.gate.inventoryDocumented)}.
      </Alert>

      <section aria-label="Privacy retention summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Destructive purge"
          value="Disabled"
          description="Counsel UNVERIFIED_BY_COUNSEL — no personal-data purge"
        />
        <MetricCard
          label="Dry-run candidates"
          value={model.dryRun?.candidateCount ?? null}
          description={
            model.availability === "unavailable"
              ? "Privacy retention could not be loaded"
              : model.dryRun
                ? `${model.dryRun.dataset} · ${model.dryRun.retentionWindowHours}h window`
                : "Count-only dry-run unavailable"
          }
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load privacy retention">
          {model.errorMessage ??
            "Privacy retention data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" && model.dryRun ? (
        <section aria-label="Retention dry-run" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Count-only dry-run
          </h2>
          <dl className="flex flex-wrap gap-x-4 gap-y-1 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
            <div>
              <dt className="inline">Dataset: </dt>
              <dd className="inline font-mono">{model.dryRun.dataset}</dd>
            </div>
            <div>
              <dt className="inline">Window hours: </dt>
              <dd className="inline font-mono">{model.dryRun.retentionWindowHours}</dd>
            </div>
            <div>
              <dt className="inline">Candidates: </dt>
              <dd className="inline font-mono">{model.dryRun.candidateCount}</dd>
            </div>
            <div>
              <dt className="inline">Rows deleted claim: </dt>
              <dd className="inline font-mono">
                {String(model.dryRun.rowsDeletedClaim)} (treated as{" "}
                {String(model.dryRun.rowsDeletedHonest)})
              </dd>
            </div>
            <div>
              <dt className="inline">Note: </dt>
              <dd className="inline">{model.dryRun.note}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
