import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { LankaQrPresentationModel } from "@/lib/lankaqr-model";

export interface LankaQrViewProps {
  model: LankaQrPresentationModel;
}

/**
 * PAY-03 LANKAQR chrome — live acquirer capture stays DISABLED.
 */
export function LankaQrView({ model }: LankaQrViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="LANKAQR"
        description="Sandbox LANKAQR / ad-hoc QR gates for the active organization. Live acquirer capture stays withheld."
      />

      <Alert variant="info" announce="none" title="Capture gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.captureMode}</span>. Live
        capture: {String(model.gate.liveCaptureAllowed)}. Sandbox intents:{" "}
        {String(model.gate.sandboxIntentsAllowed)}.
      </Alert>

      <section aria-label="LANKAQR summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Live acquirer capture"
          value="Disabled"
          description="LankaQrCaptureMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox intents"
          value={model.gate.sandboxIntentsAllowed ? "Allowed" : "Blocked"}
          description="Informational sandbox QR intents only"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load LANKAQR status">
          {model.errorMessage ?? "LANKAQR status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="LANKAQR gate detail" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Gate detail
          </h2>
          <dl className="grid gap-2 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="inline">Capture mode: </dt>
              <dd className="inline font-mono">{model.gate.captureMode}</dd>
            </div>
            <div>
              <dt className="inline">Live capture honest: </dt>
              <dd className="inline font-mono">{String(model.liveCaptureHonest)}</dd>
            </div>
            <div>
              <dt className="inline">Sandbox intents: </dt>
              <dd className="inline font-mono">{String(model.gate.sandboxIntentsAllowed)}</dd>
            </div>
            <div>
              <dt className="inline">Live capture gate: </dt>
              <dd className="inline font-mono">{String(model.gate.liveCaptureAllowed)}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
