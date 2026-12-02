import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { submitConnectorCapabilityUpdate } from "@/lib/connector-capability-actions";
import type { ConnectorCapabilityPresentation } from "@/lib/connector-capability-model";

export interface ConnectorCapabilityFormProps {
  stationId: string;
  organizationId: string;
  evseId: number;
  connectorId: number;
  capability: ConnectorCapabilityPresentation;
}

/**
 * CORE-03 capability metadata form. Blank fields submit as unknown.
 * Does not invent supported commands or claim hardware verification.
 */
export function ConnectorCapabilityForm({
  stationId,
  organizationId,
  evseId,
  connectorId,
  capability,
}: ConnectorCapabilityFormProps) {
  const { fields } = capability;

  return (
    <form action={submitConnectorCapabilityUpdate} className="space-y-3">
      <input type="hidden" name="stationId" value={stationId} />
      <input type="hidden" name="organizationId" value={organizationId} />
      <input type="hidden" name="evseId" value={evseId} />
      <input type="hidden" name="connectorId" value={connectorId} />
      <input
        type="hidden"
        name="expectedCapabilityVersion"
        value={fields.capabilityVersion}
      />

      <div className="grid gap-3 sm:grid-cols-2">
        <label className="block space-y-1.5 font-sans text-[0.8125rem]">
          <span className="font-medium text-[color:var(--vg-text-secondary)]">
            Connector standard
          </span>
          <Input
            name="connectorStandard"
            defaultValue={fields.connectorStandard ?? ""}
            placeholder="Unknown if blank"
            autoComplete="off"
          />
        </label>
        <label className="block space-y-1.5 font-sans text-[0.8125rem]">
          <span className="font-medium text-[color:var(--vg-text-secondary)]">Power type</span>
          <Select name="powerType" defaultValue={fields.powerType ?? ""}>
            <option value="">Unknown</option>
            <option value="AC">AC</option>
            <option value="DC">DC</option>
          </Select>
        </label>
        <label className="block space-y-1.5 font-sans text-[0.8125rem]">
          <span className="font-medium text-[color:var(--vg-text-secondary)]">
            Rated current (A)
          </span>
          <Input
            name="ratedCurrentAmps"
            type="number"
            inputMode="decimal"
            min="0"
            step="any"
            defaultValue={fields.ratedCurrentAmps ?? ""}
            placeholder="Unknown if blank"
          />
        </label>
        <label className="block space-y-1.5 font-sans text-[0.8125rem]">
          <span className="font-medium text-[color:var(--vg-text-secondary)]">
            Rated power (kW)
          </span>
          <Input
            name="ratedPowerKw"
            type="number"
            inputMode="decimal"
            min="0"
            step="any"
            defaultValue={fields.ratedPowerKw ?? ""}
            placeholder="Unknown if blank"
          />
        </label>
        <label className="block space-y-1.5 font-sans text-[0.8125rem] sm:col-span-2">
          <span className="font-medium text-[color:var(--vg-text-secondary)]">
            Capability source
          </span>
          <Input
            name="capabilitySource"
            defaultValue={fields.capabilitySource ?? ""}
            placeholder="Operator-asserted metadata source"
            autoComplete="off"
          />
        </label>
      </div>

      <p className="font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
        Optimistic version {fields.capabilityVersion}. Supported-command lists are not edited here
        and stay unbound from live hardware dispatch.
      </p>

      <Button type="submit" variant="secondary">
        Save capability metadata
      </Button>
    </form>
  );
}
