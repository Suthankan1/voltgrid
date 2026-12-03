import type { NextConfig } from "next";
import { PHASE_DEVELOPMENT_SERVER, PHASE_PRODUCTION_SERVER } from "next/constants.js";
import { readSharedSessionConfig } from "../shared-auth/postgres-session.ts";
import { readOidcConfig } from "./src/lib/oidc-config.mjs";

export default function nextConfig(phase: string): NextConfig {
  if (phase === PHASE_DEVELOPMENT_SERVER || phase === PHASE_PRODUCTION_SERVER) {
    const { local } = readOidcConfig();
    readSharedSessionConfig("operator", local);
  }
  return {
    logging: { incomingRequests: { ignore: [/\/api\/auth\/callback/] } },
  };
}
