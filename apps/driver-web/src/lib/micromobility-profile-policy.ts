/**
 * MIC-01 micromobility presentation policy.
 * Battery swap stays DISABLED; no passenger-car assumptions.
 */

import { BATTERY_SWAP_MODE } from "./micromobility-policy";

export type MicromobilityStatusLike = {
  batterySwapMode: string;
  batterySwapAllowed: boolean;
  profileRegistrationAllowed: boolean;
};

export type MicromobilityStatusInterpretation = {
  batterySwapMode: typeof BATTERY_SWAP_MODE;
  batterySwapAllowed: boolean;
  batterySwapClaimed: boolean;
  profileRegistrationAllowed: boolean;
  detail: string;
};

export function interpretMicromobilityStatus(
  status: MicromobilityStatusLike | null | undefined,
): MicromobilityStatusInterpretation {
  if (!status) {
    return {
      batterySwapMode: BATTERY_SWAP_MODE,
      batterySwapAllowed: false,
      batterySwapClaimed: false,
      profileRegistrationAllowed: false,
      detail: "Micromobility status unavailable. Battery swap stays DISABLED.",
    };
  }

  // Fail-closed even if server echoes batterySwapAllowed=true.
  return {
    batterySwapMode: BATTERY_SWAP_MODE,
    batterySwapAllowed: false,
    batterySwapClaimed: false,
    profileRegistrationAllowed: status.profileRegistrationAllowed === true,
    detail: `Battery swap ${BATTERY_SWAP_MODE}. Profile registration ${
      status.profileRegistrationAllowed ? "allowed" : "blocked"
    }. No passenger-car assumptions.`,
  };
}
