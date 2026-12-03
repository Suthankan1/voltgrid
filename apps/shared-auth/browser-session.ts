import type { createPostgresAuthStore } from "./postgres-session.ts";

type LoginRecord = { expiresAt: number };
type SessionRecord<User> = {
  user: User;
  token: string;
  refreshToken?: string;
  expiresAt: number;
  tokenExpiresAt: number;
};
type Authenticated<User> = { user: User; token: string; isAuthenticated: true };
const anonymous = { user: null, token: null, isAuthenticated: false } as const;
type LocalStore<Record> = {
  create(record: Record): string;
  get(handle: string): Record | undefined;
  take(handle: string): Record | undefined;
  delete(handle: string): void;
};

export function createBrowserSessionRuntime<User, Login extends LoginRecord>(
  getStore: () => ReturnType<typeof createPostgresAuthStore<Login, SessionRecord<User>>> | undefined,
  local: {
    logins: Pick<LocalStore<Login>, "create" | "take" | "delete">;
    sessions: Pick<LocalStore<SessionRecord<User>>, "create" | "get" | "delete">;
    waitForRefresh(handle: string): Promise<void> | undefined;
  },
  provider: {
    refresh(token: string): Promise<{ accessToken: string; refreshToken?: string }>;
    verify(previous: User, tokens: { accessToken: string; refreshToken: string }, expiresAt: number): Promise<SessionRecord<User>>;
    revoke(token: string): Promise<void>;
    sameUser(left: User, right: User): boolean;
  },
) {
  type Store = NonNullable<ReturnType<typeof getStore>>;

  async function revokeProviderSession(session: SessionRecord<User> | undefined) {
    if (!session?.refreshToken) return;
    try {
      await provider.revoke(session.refreshToken);
    } catch {
      // Provider availability does not affect an already invalidated grant.
    }
  }

  async function collectRevokedSession(store: Store, handle: string) {
    try {
      await revokeProviderSession(await store.collectRevokedSession(handle));
    } catch {
      // A collector may outlast its lock budget after the grant is removed.
    }
  }

  return {
    async issueBrowserLogin(record: Login, previous?: string) {
      const store = getStore();
      if (store) {
        if (previous) await store.discardLogin(previous);
        return store.issueLogin(record);
      }
      if (previous) local.logins.delete(previous);
      return local.logins.create(record);
    },
    async consumeBrowserLogin(handle: string) {
      const store = getStore();
      return store ? store.takeLogin(handle) : local.logins.take(handle);
    },
    async issueBrowserSession(record: SessionRecord<User>, previous?: string) {
      const store = getStore();
      if (store) {
        if (previous) {
          await store.revokeSession(previous);
        }
        return store.issueSession(record);
      }
      if (previous) local.sessions.delete(previous);
      return local.sessions.create(record);
    },
    async getBrowserSessionRecord(handle: string) {
      const store = getStore();
      return store ? store.readSession(handle) : local.sessions.get(handle);
    },
    async logoutBrowserSession(handle: string) {
      const store = getStore();
      if (store) {
        await store.revokeSession(handle);
        await collectRevokedSession(store, handle);
        return;
      }
      const session = local.sessions.get(handle);
      local.sessions.delete(handle);
      if (session) await local.waitForRefresh(handle);
      await revokeProviderSession(session);
    },
    async resolveSharedSession(handle: string): Promise<Authenticated<User> | typeof anonymous | undefined> {
      const store = getStore();
      if (!store) return;
      const initial = await store.readSession(handle);
      if (!initial) return anonymous;
      if (initial.tokenExpiresAt > Date.now() + 15_000) {
        return { user: initial.user, token: initial.token, isAuthenticated: true };
      }

      const resolution = await store.updateSession(handle, async current => {
        // The current request does not own the rotation if a peer already
        // replaced the snapshot before this transaction acquired the lock.
        if (current.token !== initial.token || current.refreshToken !== initial.refreshToken
          || current.tokenExpiresAt !== initial.tokenExpiresAt) return { value: "current" };
        let rotated: SessionRecord<User> | undefined;
        try {
          if (!current.refreshToken) throw new Error("OIDC session requires sign-in");
          const tokens = await provider.refresh(current.refreshToken);
          const refreshToken = tokens.refreshToken ?? current.refreshToken;
          // Preserve the newest refresh token for a logout collector even if
          // token verification or membership subsequently fails.
          rotated = { ...current, refreshToken };
          const updated = await provider.verify(current.user, { ...tokens, refreshToken }, current.expiresAt);
          return { value: "current", save: updated };
        } catch {
          return { value: "revoked", revoke: true, save: rotated };
        }
      });

      if (resolution === "revoked") {
        await collectRevokedSession(store, handle);
        return anonymous;
      }
      const active = await store.readSession(handle);
      if (!active || active.tokenExpiresAt <= Date.now()) return anonymous;
      return { user: active.user, token: active.token, isAuthenticated: true };
    },
    async invalidateMembershipSession(handle: string, snapshot: SessionRecord<User>) {
      const store = getStore();
      if (!store) {
        local.sessions.delete(handle);
        return;
      }
      const revoked = await store.updateSession(handle, async current => {
        const matches = current.token === snapshot.token && provider.sameUser(current.user, snapshot.user);
        return { value: matches, revoke: matches };
      });
      if (revoked) await collectRevokedSession(store, handle);
    },
  };
}
