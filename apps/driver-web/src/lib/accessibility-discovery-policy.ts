/**
 * DRV-11 accessibility discovery policy.
 * Unknown must stay distinct; inference from photos/charger type stays disabled.
 */

export type AccessibilityInferenceMode = "DISABLED";
export type AccessibilityAttributeValue = "UNKNOWN" | "VERIFIED_YES" | "VERIFIED_NO";

export const ACCESSIBILITY_INFERENCE_MODE: AccessibilityInferenceMode = "DISABLED";

export function mayInferAccessibilityFromPhoto(): boolean {
  return ACCESSIBILITY_INFERENCE_MODE !== "DISABLED";
}

export function isVerifiedAccessible(value: AccessibilityAttributeValue): boolean {
  return value === "VERIFIED_YES";
}

export function treatUnknownAsInaccessible(value: AccessibilityAttributeValue): boolean {
  // Product rule: never treat UNKNOWN as no/inaccessible for filtering guarantees.
  return false;
}
