import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { ComplianceRegistryPresentationModel } from "@/lib/compliance-registry-model";

export interface ComplianceRegistryViewProps {
  model: ComplianceRegistryPresentationModel;
}

/**
 * ADM-01 compliance registry chrome — counsel UNVERIFIED; commercial activation withheld.
 */
export function ComplianceRegistryView({ model }: ComplianceRegistryViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Compliance registry"
        description="Review EMSP/CPO authority records. Counsel sources stay unverified; commercial activation stays withheld."
      />

      <Alert variant="info" announce="none" title="Counsel and activation gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.gate.counselVerificationMode}
        </span>
        . Counsel verified sources: {String(model.gate.counselVerifiedSourcesPresent)}.
        Commercial activation by default:{" "}
        {String(model.gate.commercialActivationAllowedByDefault)}.
      </Alert>

      <section aria-label="Compliance summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Authority records"
          value={model.recordCount}
          description={
            model.availability === "unavailable"
              ? "Compliance registry could not be loaded"
              : "Active-organization authority records"
          }
        />
        <MetricCard
          label="Commercial activation"
          value="Withheld"
          description="UNVERIFIED_BY_DEFAULT — no go-live claim"
        />
      </section>

      {model.activationReason ? (
        <Alert variant="info" announce="none" title="Activation evaluation">
          Allowed (UI): {String(model.activationAllowed)}. {model.activationReason}
        </Alert>
      ) : null}

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load compliance registry">
          {model.errorMessage ??
            "Compliance registry data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No authority records"
          description="Station Service returned no compliance authority records for this organization. Counsel stays UNVERIFIED_BY_DEFAULT; commercial activation stays withheld."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Authority records" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Authority records
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.authorityType} · {item.issuer}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.reviewStatus}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Record ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Legal source: </dt>
                    <dd className="inline font-mono">{item.legalSourceId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Scope: </dt>
                    <dd className="inline font-mono">{item.scopeLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Effective: </dt>
                    <dd className="inline font-mono">
                      {item.effectiveFrom}
                      {item.expiresAt ? ` → ${item.expiresAt}` : ""}
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Counsel verified claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.counselVerifiedClaim)} (treated as unverified)
                    </dd>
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
