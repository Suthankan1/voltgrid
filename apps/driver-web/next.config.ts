import type { NextConfig } from "next";
import { PHASE_PRODUCTION_SERVER } from "next/constants.js";
import { readSharedSessionConfig } from "../shared-auth/postgres-session.ts";
import { readOidcConfig } from "./src/lib/oidc-config.mjs";

export default function nextConfig(phase: string): NextConfig {
  if (phase === PHASE_PRODUCTION_SERVER && process.env.OIDC_ISSUER) {
    const { local } = readOidcConfig();
    readSharedSessionConfig("driver", local);
  }
  return {
    reactStrictMode: true,
    logging: { incomingRequests: { ignore: [/\/api\/auth\/callback/] } },
  };
}
