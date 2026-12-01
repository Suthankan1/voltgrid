/** Installable PWA manifest model for the driver shell (DRV-01). */
export type DriverWebManifest = {
  name: string;
  short_name: string;
  description: string;
  start_url: string;
  display: "standalone";
  background_color: string;
  theme_color: string;
  lang: string;
  orientation: "portrait-primary";
  icons: Array<{ src: string; sizes: string; type: string; purpose?: string }>;
};

export function buildDriverManifest(): DriverWebManifest {
  return {
    name: "VoltGrid Driver",
    short_name: "VoltGrid",
    description:
      "VoltGrid driver shell for charger discovery and session status. Live charging and payments stay gated.",
    start_url: "/discover",
    display: "standalone",
    background_color: "#0f1419",
    theme_color: "#0f1419",
    lang: "en",
    orientation: "portrait-primary",
    icons: [
      {
        src: "/icons/driver-192.png",
        sizes: "192x192",
        type: "image/png",
        purpose: "any",
      },
      {
        src: "/icons/driver-512.png",
        sizes: "512x512",
        type: "image/png",
        purpose: "any maskable",
      },
    ],
  };
}
