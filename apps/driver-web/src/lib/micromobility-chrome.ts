import type { MicromobilitySnapshot } from "./micromobility-api";
import { BATTERY_SWAP_MODE } from "./micromobility-policy";

export type MicromobilityChromeModel = {
  title: string;
  availability: "live" | "unavailable";
  gateDetail: string;
  message: string | null;
  batterySwapMode: typeof BATTERY_SWAP_MODE;
  batterySwapAllowed: boolean;
  batterySwapClaimed: boolean;
  profileRegistrationAllowed: boolean;
  vehicleClasses: string[];
};

export function buildMicromobilityChromeModel(
  snapshot: MicromobilitySnapshot | null | undefined,
): MicromobilityChromeModel {
  const base = {
    title: "Micromobility",
    batterySwapMode: BATTERY_SWAP_MODE,
    batterySwapAllowed: false,
    batterySwapClaimed: false,
    vehicleClasses: ["TWO_WHEELER", "THREE_WHEELER"],
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.interpretation.detail ?? "Micromobility gates pending.",
      message: snapshot?.message ?? "Micromobility status could not be loaded.",
      profileRegistrationAllowed: false,
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: snapshot.interpretation.detail,
    message: null,
    profileRegistrationAllowed: snapshot.interpretation.profileRegistrationAllowed,
    batterySwapAllowed: false,
    batterySwapClaimed: false,
  };
}
