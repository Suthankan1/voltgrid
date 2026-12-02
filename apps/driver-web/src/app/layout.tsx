import type { Metadata, Viewport } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "VoltGrid Driver",
  description:
    "VoltGrid driver shell for charger discovery and session status. Live charging and payments stay gated.",
  manifest: "/manifest.webmanifest",
  applicationName: "VoltGrid",
};

export const viewport: Viewport = {
  themeColor: "#0f1419",
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
