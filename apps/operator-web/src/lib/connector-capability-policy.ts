/**
 * CORE-03 connector capability policy.
 * Hardware verification / simulator reconciliation stay DISABLED.
 * Null ratings remain unknown — never invent power or standards.
 */

export type HardwareVerificationMode = "DISABLED";

export const HARDWARE_VERIFICATION_MODE: HardwareVerificationMode = "DISABLED";

export function mayClaimHardwareVerified(): boolean {
  return HARDWARE_VERIFICATION_MODE !== "DISABLED";
}

export function mayInventMissingRatings(): boolean {
  return false;
}

export type ConnectorCapabilityGateLike = {
  hardwareVerificationMode: string;
  hardwareVerificationEnabled: boolean;
  commercialActivationWired: boolean;
};

export type ConnectorCapabilityGateInterpretation = {
  hardwareVerificationMode: HardwareVerificationMode;
  hardwareVerificationEnabled: boolean;
  commercialActivationWired: boolean;
  detail: string;
};

/**
 * Fail-closed CORE-03 gates for operator UI.
 * GraphQL ENABLED / wired echoes still render as DISABLED / false.
 */
export function interpretConnectorCapabilityGate(
  status: ConnectorCapabilityGateLike | null | undefined,
): ConnectorCapabilityGateInterpretation {
  if (!status) {
    return {
      hardwareVerificationMode: HARDWARE_VERIFICATION_MODE,
      hardwareVerificationEnabled: false,
      commercialActivationWired: false,
      detail:
        "Connector capability gates could not be verified — hardware verification stays DISABLED; unknown ratings stay unknown.",
    };
  }

  const reported = status.hardwareVerificationMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    status.hardwareVerificationEnabled === true ||
    status.commercialActivationWired === true;

  return {
    hardwareVerificationMode: HARDWARE_VERIFICATION_MODE,
    hardwareVerificationEnabled: false,
    commercialActivationWired: false,
    detail: suspicious
      ? "Hardware verification stays DISABLED regardless of GraphQL echoes — unknown ratings are never invented; live hardware reconciliation stays withheld."
      : "Hardware verification is DISABLED. Operator metadata may be recorded with optimistic versioning; unknown ratings stay unknown and live hardware stays unwired.",
  };
}

/** Empty / whitespace-only strings are treated as unknown (null), never as invented values. */
export function normalizeOptionalCapabilityText(
  value: string | null | undefined,
): string | null {
  if (typeof value !== "string") {
    return null;
  }
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : null;
}

export function normalizeOptionalPositiveNumber(
  value: string | number | null | undefined,
): number | null {
  if (value === null || value === undefined || value === "") {
    return null;
  }
  const n = typeof value === "number" ? value : Number(String(value).trim());
  if (!Number.isFinite(n) || n <= 0) {
    return null;
  }
  return n;
}

export function normalizePowerType(
  value: string | null | undefined,
): "AC" | "DC" | null {
  const normalized = normalizeOptionalCapabilityText(value)?.toUpperCase() ?? null;
  if (normalized === "AC" || normalized === "DC") {
    return normalized;
  }
  return null;
}
