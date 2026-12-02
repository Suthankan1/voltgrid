import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { WalletPresentationModel } from "@/lib/wallet-model";

export interface WalletViewProps {
  model: WalletPresentationModel;
}

/**
 * PAY-04 wallet dashboard — live money movement stays DISABLED.
 */
export function WalletView({ model }: WalletViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Wallet"
        description="Sandbox wallet ledger for the active organization. Live top-up and payout stay gated."
      />

      <Alert variant="info" announce="none" title="Wallet live-money gate">
        {model.gateDetail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.liveMode}</span>.
      </Alert>

      <section aria-label="Wallet summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Live money movement"
          value="Disabled"
          description="WalletLiveMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox ledger"
          value={model.sandboxLedgerAllowed ? "Allowed" : "Blocked"}
          description="Informational sandbox balances only"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load wallet status">
          {model.errorMessage ?? "Wallet status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" && model.account == null ? (
        <Alert variant="info" announce="none" title="Sandbox account probe">
          Set OPERATOR_WALLET_OWNER_SUBJECT_ID to load walletAccountByOwner for a sandbox owner.
          No live top-up or payout chrome in this slice.
          {model.ownerSubjectId
            ? ` Owner ${model.ownerSubjectId} has no sandbox account yet.`
            : null}
        </Alert>
      ) : null}

      {model.account ? (
        <section aria-label="Sandbox wallet account" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox account
          </h2>
          <dl className="grid gap-2 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="inline">Account: </dt>
              <dd className="inline font-mono">{model.account.id}</dd>
            </div>
            <div>
              <dt className="inline">Owner: </dt>
              <dd className="inline font-mono">{model.account.ownerSubjectId}</dd>
            </div>
            <div>
              <dt className="inline">Available LKR: </dt>
              <dd className="inline font-mono">{model.account.availableBalanceLkr}</dd>
            </div>
            <div>
              <dt className="inline">Held LKR: </dt>
              <dd className="inline font-mono">{model.account.heldBalanceLkr}</dd>
            </div>
            <div>
              <dt className="inline">Status: </dt>
              <dd className="inline font-mono">{model.account.status}</dd>
            </div>
            <div>
              <dt className="inline">Updated: </dt>
              <dd className="inline font-mono">{model.account.updatedAt}</dd>
            </div>
            <div>
              <dt className="inline">Live money authorized: </dt>
              <dd className="inline font-mono">
                {String(model.account.liveMoneyMovementAuthorized)}
              </dd>
            </div>
            <div>
              <dt className="inline">Live top-up / payout claimed: </dt>
              <dd className="inline font-mono">
                {String(model.account.liveTopUpClaimed || model.account.livePayoutClaimed)}
              </dd>
            </div>
            <div className="sm:col-span-2">
              <dt className="inline">Note: </dt>
              <dd className="inline">{model.account.note}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
