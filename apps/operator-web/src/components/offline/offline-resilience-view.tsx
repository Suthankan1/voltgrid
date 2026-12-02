import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { OfflineResiliencePresentationModel } from "@/lib/offline-resilience-model";

export interface OfflineResilienceViewProps {
  model: OfflineResiliencePresentationModel;
}

/**
 * OPS-05 offline resilience dashboard — offline start / live dispatch stay DISABLED.
 */
export function OfflineResilienceView({ model }: OfflineResilienceViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Offline resilience"
        description="Charger disconnect posture for the active organization. Offline start stays gated."
      />

      <Alert variant="info" announce="none" title="Offline capability gate">
        {model.gate.detail} Reported charger mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.gate.chargerOfflineCapabilityMode}
        </span>
        . Live dispatch:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.liveHardwareDispatchMode}</span>.
      </Alert>

      <section aria-label="Offline resilience summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Universal offline start"
          value="Disabled"
          description="ChargerOfflineCapabilityMode stays DISABLED"
        />
        <MetricCard
          label="Remote while offline"
          value="Disabled"
          description="LiveHardwareDispatchMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load offline resilience">
          {model.errorMessage ?? "Offline resilience could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" && model.disposition == null ? (
        <Alert variant="info" announce="none" title="Disconnect disposition probe">
          Set OPERATOR_OFFLINE_PROBE_COMMAND_STATUS (for example PENDING) to evaluate
          offlineDisconnectDisposition for a command status. Optional
          OPERATOR_OFFLINE_PROBE_TRANSACTION_ID attaches a known session for reconciliation
          candidate posture only.
        </Alert>
      ) : null}

      {model.disposition ? (
        <section aria-label="Disconnect disposition" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Disconnect disposition
          </h2>
          <p className="font-sans text-[0.875rem] text-[color:var(--vg-text-secondary)]">
            Probe command status{" "}
            <span className="font-mono">{model.probeCommandStatus ?? "n/a"}</span>
          </p>
          <dl className="grid gap-2 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="inline">Mark PENDING uncertain: </dt>
              <dd className="inline font-mono">
                {String(model.disposition.markPendingCommandUncertain)}
              </dd>
            </div>
            <div>
              <dt className="inline">Queue reconciliation candidate: </dt>
              <dd className="inline font-mono">
                {String(model.disposition.queueReconciliationCandidate)}
              </dd>
            </div>
            <div>
              <dt className="inline">Billing posture: </dt>
              <dd className="inline font-mono">{model.disposition.billingLabel}</dd>
            </div>
            <div>
              <dt className="inline">Offline start claimed: </dt>
              <dd className="inline font-mono">{String(model.disposition.offlineStartClaimed)}</dd>
            </div>
            <div>
              <dt className="inline">Remote while offline claimed: </dt>
              <dd className="inline font-mono">
                {String(model.disposition.remoteWhileOfflineClaimed)}
              </dd>
            </div>
            <div>
              <dt className="inline">Definitive billing claimed: </dt>
              <dd className="inline font-mono">
                {String(model.disposition.definitiveBillingClaimed)}
              </dd>
            </div>
            <div className="sm:col-span-2">
              <dt className="inline">Detail: </dt>
              <dd className="inline">{model.disposition.detail}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
