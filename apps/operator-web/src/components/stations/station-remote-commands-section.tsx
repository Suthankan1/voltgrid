import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import {
  submitRemoteStart,
  submitRemoteStop,
} from "@/lib/remote-command-actions";
import type { StationDetailPresentationModel } from "@/lib/station-detail-model";
import { StationDetailRetryState } from "./station-detail-retry-state";

export interface StationRemoteCommandsSectionProps {
  model: StationDetailPresentationModel;
}

/**
 * OPS-01 operator remote start/stop controls. Capability-unknown connectors never
 * enable start; offline/stale availability is fail-closed in the UI before submit.
 */
export function StationRemoteCommandsSection({
  model,
}: StationRemoteCommandsSectionProps) {
  const { remoteOperations } = model;
  const startEligible = remoteOperations.startOptions.filter(
    option => option.decision.allowed,
  );
  const startBlocked = remoteOperations.startOptions.filter(
    option => !option.decision.allowed,
  );

  return (
    <section aria-labelledby="station-remote-ops-title" className="space-y-4">
      <Card padding="md">
        <CardHeader>
          <div className="min-w-0 flex-1">
            <CardTitle id="station-remote-ops-title">Remote operations</CardTitle>
            <CardDescription>
              Capability-gated remote start and stop. Unknown connector capability,
              offline stations, and non-fresh availability never enable commands.
              Unlock, reset, and firmware remain unavailable.
            </CardDescription>
          </div>
        </CardHeader>
      </Card>

      {model.isOffline ? (
        <Alert variant="warning" announce="polite" title="Remote commands withheld">
          Station is reported offline. Remote start and stop stay disabled until
          connectivity is restored.
        </Alert>
      ) : null}

      {model.connectorsAvailability === "unavailable" ? (
        <StationDetailRetryState
          headingAs="h3"
          title="Unable to evaluate remote command capability"
          message={
            model.connectorsError ??
            "Connector capability data could not be loaded from Station Service."
          }
        />
      ) : null}

      <Card padding="md">
        <CardHeader>
          <CardTitle>Remote start</CardTitle>
          <CardDescription>
            Requires verified RequestStartTransaction capability, ONLINE station,
            and definitive AVAILABLE connector status.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {startEligible.length === 0 ? (
            <EmptyState
              kind="empty"
              headingAs="h3"
              title="No start-capable connectors"
              description={
                startBlocked[0]?.decision.reason ??
                "No connector reports a verified remote-start capability."
              }
            />
          ) : (
            <form action={submitRemoteStart} className="space-y-3">
              <input type="hidden" name="stationId" value={model.station.id} />
              <input
                type="hidden"
                name="organizationId"
                value={remoteOperations.organizationId ?? ""}
              />
              <label className="block space-y-1.5 font-sans text-[0.8125rem]">
                <span className="font-medium text-[color:var(--vg-text-secondary)]">
                  Connector / EVSE
                </span>
                <Select name="evseId" required defaultValue={String(startEligible[0].evseId)}>
                  {startEligible.map(option => (
                    <option
                      key={`${option.evseId}:${option.connectorId}`}
                      value={option.evseId}
                    >
                      {option.compositeLabel}
                    </option>
                  ))}
                </Select>
              </label>
              <label className="block space-y-1.5 font-sans text-[0.8125rem]">
                <span className="font-medium text-[color:var(--vg-text-secondary)]">
                  Id token
                </span>
                <Input
                  name="idToken"
                  required
                  autoComplete="off"
                  placeholder="RFID / token value"
                />
              </label>
              <Button type="submit" variant="primary">
                Request remote start
              </Button>
            </form>
          )}

          {startBlocked.length > 0 ? (
            <ul className="space-y-2 border-t border-[color:var(--vg-border)] pt-3 font-sans text-[0.8125rem] text-[color:var(--vg-text-secondary)]">
              {startBlocked.map(option => (
                <li key={`${option.evseId}:${option.connectorId}`}>
                  <span className="font-medium text-[color:var(--vg-text-primary)]">
                    {option.compositeLabel}:
                  </span>{" "}
                  {option.decision.reason}
                </li>
              ))}
            </ul>
          ) : null}
        </CardContent>
      </Card>

      <Card padding="md">
        <CardHeader>
          <CardTitle>Remote stop</CardTitle>
          <CardDescription>
            Requires verified RequestStopTransaction capability and an active session.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {!remoteOperations.stopDecision.allowed ? (
            <EmptyState
              kind="empty"
              headingAs="h3"
              title="Remote stop unavailable"
              description={remoteOperations.stopDecision.reason}
            />
          ) : (
            <form action={submitRemoteStop} className="space-y-3">
              <input type="hidden" name="stationId" value={model.station.id} />
              <input
                type="hidden"
                name="organizationId"
                value={remoteOperations.organizationId ?? ""}
              />
              <label className="block space-y-1.5 font-sans text-[0.8125rem]">
                <span className="font-medium text-[color:var(--vg-text-secondary)]">
                  Active session
                </span>
                <Select
                  name="transactionId"
                  required
                  defaultValue={remoteOperations.stopOptions[0]?.transactionId}
                >
                  {remoteOperations.stopOptions.map(option => (
                    <option key={option.transactionId} value={option.transactionId}>
                      {option.transactionId} · {option.compositeEndpoint}
                    </option>
                  ))}
                </Select>
              </label>
              <Button type="submit" variant="secondary">
                Request remote stop
              </Button>
            </form>
          )}
        </CardContent>
      </Card>

      <Card padding="md">
        <CardHeader>
          <CardTitle>Extended commands</CardTitle>
          <CardDescription>
            Station GraphQL `remoteCommandCapabilityStatus` keeps unlock, reset,
            ChangeAvailability, and firmware DISABLED. CommercialActivationGate
            remains unwired.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-3">
          {remoteOperations.capabilityError ? (
            <Alert
              variant="warning"
              announce="polite"
              title="Capability status unavailable"
            >
              {remoteOperations.capabilityError} Extended commands stay withheld.
            </Alert>
          ) : null}
          <EmptyState
            kind="empty"
            headingAs="h3"
            title="Extended remote commands unavailable"
            description={remoteOperations.capabilityDetail}
          />
          <dl className="grid gap-2 border-t border-[color:var(--vg-border)] pt-3 font-sans text-[0.8125rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="font-medium text-[color:var(--vg-text-primary)]">
                Start/stop gated
              </dt>
              <dd>
                {remoteOperations.capabilityStatus.startStopCapabilityGated
                  ? "Yes"
                  : "No"}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-[color:var(--vg-text-primary)]">
                Unlock / reset / availability / firmware
              </dt>
              <dd>
                {[
                  remoteOperations.capabilityStatus.unlockEnabled,
                  remoteOperations.capabilityStatus.resetEnabled,
                  remoteOperations.capabilityStatus.changeAvailabilityEnabled,
                  remoteOperations.capabilityStatus.firmwareUpdateEnabled,
                ].some(Boolean)
                  ? "Enabled"
                  : "DISABLED"}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-[color:var(--vg-text-primary)]">
                CommercialActivationGate
              </dt>
              <dd>
                {remoteOperations.capabilityStatus.commercialActivationWired
                  ? "Wired"
                  : "Unwired"}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-[color:var(--vg-text-primary)]">
                Status source
              </dt>
              <dd>{remoteOperations.capabilityAvailability}</dd>
            </div>
          </dl>
        </CardContent>
      </Card>
    </section>
  );
}
