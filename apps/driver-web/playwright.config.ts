import { defineConfig } from "@playwright/test";

const origin = "http://127.0.0.1:4342";

export default defineConfig({
  testDir: "./e2e",
  use: { baseURL: origin, screenshot: "only-on-failure" },
  projects: [
    { name: "desktop", use: { viewport: { width: 1280, height: 800 } } },
    { name: "mobile", use: { viewport: { width: 320, height: 640 } } },
  ],
  webServer: {
    command: "node node_modules/next/dist/bin/next start --hostname 127.0.0.1 --port 4342",
    url: origin,
    reuseExistingServer: false,
    env: { DRIVER_WEB_ORIGIN: origin, OIDC_LOCAL_HTTP: "true", STATION_GRAPHQL_URL: "", OIDC_ISSUER: "" },
  },
});
