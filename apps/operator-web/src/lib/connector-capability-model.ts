import type { StationConnector } from "./station-api";
import {
  HARDWARE_VERIFICATION_MODE,
  interpretConnectorCapabilityGate,
} from "./connector-capability-policy";

export type ConnectorCapabilityFields = {
  connectorStandard: string | null;
  powerType: string | null;
  ratedCurrentAmps: number | null;
  ratedPowerKw: number | null;
  capabilitySource: string | null;
  capabilityVerifiedAt: string | null;
  capabilityVersion: number;
};

export type ConnectorCapabilityPresentation = {
  connectorStandardLabel: string;
  powerTypeLabel: string;
  ratedCurrentLabel: string;
  ratedPowerLabel: string;
  capabilitySourceLabel: string;
  capabilityVerifiedAtLabel: string;
  capabilityVersionLabel: string;
  hardwareVerificationLabel: string;
  gateDetail: string;
  fields: ConnectorCapabilityFields;
};

const UNKNOWN = "Unknown";

function displayText(value: string | null | undefined): string {
  if (typeof value !== "string" || value.trim().length === 0) {
    return UNKNOWN;
  }
  return value.trim();
}

function displayNumber(value: number | null | undefined, unit: string): string {
  if (typeof value !== "number" || !Number.isFinite(value)) {
    return UNKNOWN;
  }
  return `${value} ${unit}`;
}

export function extractConnectorCapabilityFields(
  connector: StationConnector,
): ConnectorCapabilityFields {
  return {
    connectorStandard:
      typeof connector.connectorStandard === "string" && connector.connectorStandard.trim()
        ? connector.connectorStandard.trim()
        : null,
    powerType:
      typeof connector.powerType === "string" && connector.powerType.trim()
        ? connector.powerType.trim()
        : null,
    ratedCurrentAmps:
      typeof connector.ratedCurrentAmps === "number" && Number.isFinite(connector.ratedCurrentAmps)
        ? connector.ratedCurrentAmps
        : null,
    ratedPowerKw:
      typeof connector.ratedPowerKw === "number" && Number.isFinite(connector.ratedPowerKw)
        ? connector.ratedPowerKw
        : null,
    capabilitySource:
      typeof connector.capabilitySource === "string" && connector.capabilitySource.trim()
        ? connector.capabilitySource.trim()
        : null,
    capabilityVerifiedAt:
      typeof connector.capabilityVerifiedAt === "string" && connector.capabilityVerifiedAt.trim()
        ? connector.capabilityVerifiedAt.trim()
        : null,
    capabilityVersion: Number.isSafeInteger(connector.capabilityVersion)
      ? Number(connector.capabilityVersion)
      : 0,
  };
}

/**
 * Present CORE-03 capability for operator UI. Nulls stay Unknown; hardware verification stays DISABLED.
 */
export function buildConnectorCapabilityPresentation(
  connector: StationConnector,
): ConnectorCapabilityPresentation {
  const fields = extractConnectorCapabilityFields(connector);
  const gate = interpretConnectorCapabilityGate({
    hardwareVerificationMode: HARDWARE_VERIFICATION_MODE,
    hardwareVerificationEnabled: false,
    commercialActivationWired: false,
  });

  return {
    connectorStandardLabel: displayText(fields.connectorStandard),
    powerTypeLabel: displayText(fields.powerType),
    ratedCurrentLabel: displayNumber(fields.ratedCurrentAmps, "A"),
    ratedPowerLabel: displayNumber(fields.ratedPowerKw, "kW"),
    capabilitySourceLabel: displayText(fields.capabilitySource),
    capabilityVerifiedAtLabel: displayText(fields.capabilityVerifiedAt),
    capabilityVersionLabel: String(fields.capabilityVersion),
    hardwareVerificationLabel: gate.hardwareVerificationMode,
    gateDetail: gate.detail,
    fields,
  };
}
