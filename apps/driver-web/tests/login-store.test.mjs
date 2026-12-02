import { testLoginStore } from "../../../integration-tests/oidc/login-store-contract.mjs";

await testLoginStore(new URL("../src/lib/auth-store.ts", import.meta.url));
