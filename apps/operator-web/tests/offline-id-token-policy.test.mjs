import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  OfflineLocalListMode,
  OFFLINE_LOCAL_LIST_MODE,
  currentOfflineLocalListMode,
  mayAuthorizeIdTokenFromLocalListOffline,
  maySyncLocalListToCharger,
  sendLocalListEnabled,
} from "../src/lib/offline-id-token-policy.ts";

describe("AUTH-02 offline idToken policy", () => {
  it("keeps OfflineLocalListMode DISABLED", () => {
    assert.equal(OFFLINE_LOCAL_LIST_MODE, OfflineLocalListMode.DISABLED);
    assert.equal(currentOfflineLocalListMode(), "DISABLED");
  });

  it("denies SendLocalList and offline idToken authorize while DISABLED", () => {
    assert.equal(sendLocalListEnabled(), false);
    assert.equal(maySyncLocalListToCharger(), false);
    assert.equal(mayAuthorizeIdTokenFromLocalListOffline(), false);
  });
});
