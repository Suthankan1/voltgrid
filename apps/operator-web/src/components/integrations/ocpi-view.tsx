import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { OcpiPresentationModel } from "@/lib/ocpi-model";

export interface OcpiViewProps {
  model: OcpiPresentationModel;
}

/**
 * INT-01 OCPI readiness chrome — live partner module sync stays DISABLED.
 */
export function OcpiView({ model }: OcpiViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="OCPI readiness"
        description="Review sandbox credential handshakes. Live partner module sync stays disabled."
      />

      <Alert variant="info" announce="none" title="Activation gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.activationMode}</span>.
        Target {model.gate.targetVersion} / compat {model.gate.compatVersion}. Live sync:{" "}
        {String(model.gate.livePartnerSyncAllowed)}. Sandbox negotiation:{" "}
        {String(model.gate.sandboxNegotiationAllowed)}.
      </Alert>

      <section aria-label="OCPI summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Handshakes"
          value={model.handshakeCount}
          description={
            model.availability === "unavailable"
              ? "OCPI handshakes could not be loaded"
              : "Active-organization sandbox credential handshakes"
          }
        />
        <MetricCard
          label="Live partner sync"
          value="Disabled"
          description="OcpiActivationMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load OCPI">
          {model.errorMessage ?? "OCPI data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No OCPI handshakes"
          description="Station Service returned no sandbox credential handshakes for this organization. Live partner module sync stays DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="OCPI handshakes" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox handshakes
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.role} · {item.status}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    liveSync={String(item.liveSyncAuthorizedHonest)}
                    {item.liveModulesHonest ? "" : " · live modules withheld"}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Handshake ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Partner: </dt>
                    <dd className="inline font-mono">{item.partnerPartyId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Version: </dt>
                    <dd className="inline font-mono">{item.targetVersion}</dd>
                  </div>
                  <div>
                    <dt className="inline">Modules: </dt>
                    <dd className="inline font-mono">{item.modulesAdvertisedLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Live modules claimed: </dt>
                    <dd className="inline font-mono">{item.modulesLiveEnabledCount}</dd>
                  </div>
                  <div>
                    <dt className="inline">Token A fp: </dt>
                    <dd className="inline font-mono">{item.tokenAFingerprint}</dd>
                  </div>
                  <div>
                    <dt className="inline">Live sync claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.liveSyncAuthorizedClaim)} (treated as false)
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
