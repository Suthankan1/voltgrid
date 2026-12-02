import { cache } from "react";
import path from "node:path";
import { createAuthStore } from "./auth-store";
import { appOrigin, getProvider, oidc } from "./oidc";

export interface AuthUser {
  userId: string;
  email: string;
  name: string;
  roles: string[];
  activeOrganizationId: string;
}

export interface AuthSession {
  user: AuthUser | null;
  token: string | null;
  isAuthenticated: boolean;
}

type Login = { expiresAt: number; verifier: string; state: string; nonce: string };
type Session = {
  expiresAt: number;
  tokenExpiresAt: number;
  user: AuthUser;
  token: string;
  refreshToken?: string;
};

const refreshLocks = new Map<string, Promise<void>>();

function authStoreDirectory(kind: "logins" | "sessions") {
  const root = process.env.VOLTGRID_AUTH_STORE_DIR?.trim();
  return root ? path.join(root, kind) : undefined;
}

const stores = globalThis as typeof globalThis & {
  voltgridLogins?: ReturnType<typeof createAuthStore<Login>>;
  voltgridSessions?: ReturnType<typeof createAuthStore<Session>>;
  voltgridAuthStoreRoot?: string;
};

function bindStores() {
  const root = process.env.VOLTGRID_AUTH_STORE_DIR?.trim() ?? "";
  if (stores.voltgridAuthStoreRoot === root && stores.voltgridLogins && stores.voltgridSessions) {
    return;
  }
  stores.voltgridAuthStoreRoot = root;
  stores.voltgridLogins = createAuthStore<Login>(1000, { directory: authStoreDirectory("logins") });
  stores.voltgridSessions = createAuthStore<Session>(10000, { directory: authStoreDirectory("sessions") });
}

bindStores();

export const logins = {
  create: (record: Login) => (bindStores(), stores.voltgridLogins!.create(record)),
  get: (id: string) => (bindStores(), stores.voltgridLogins!.get(id)),
  take: (id: string) => (bindStores(), stores.voltgridLogins!.take(id)),
  save: (id: string, record: Login) => (bindStores(), stores.voltgridLogins!.save(id, record)),
  delete: (id: string) => (bindStores(), stores.voltgridLogins!.delete(id)),
};

export const sessions = {
  create: (record: Session) => (bindStores(), stores.voltgridSessions!.create(record)),
  get: (id: string) => (bindStores(), stores.voltgridSessions!.get(id)),
  save: (id: string, record: Session) => (bindStores(), stores.voltgridSessions!.save(id, record)),
  delete: (id: string) => (bindStores(), stores.voltgridSessions!.delete(id)),
};

export const SESSION_COOKIE_NAME = "voltgrid_session";
export const LOGIN_COOKIE_NAME = "voltgrid_oidc";
export const SESSION_MAX_AGE = 8 * 60 * 60;
export const LOGIN_MAX_AGE = 5 * 60;
export const PRIVATE_HEADERS = { "Cache-Control": "private, no-store" };

export function sameAuthUser(left: AuthUser, right: AuthUser) {
  return left.userId === right.userId
    && left.email === right.email
    && left.name === right.name
    && left.activeOrganizationId === right.activeOrganizationId
    && left.roles.length === right.roles.length
    && left.roles.every((role, index) => role === right.roles[index]);
}

export function sameSessionSnapshot(left: Session, right: Session) {
  return left.token === right.token
    && left.refreshToken === right.refreshToken
    && left.tokenExpiresAt === right.tokenExpiresAt
    && left.expiresAt === right.expiresAt
    && sameAuthUser(left.user, right.user);
}

export function cookieOptions(maxAge: number) {
  return {
    httpOnly: true,
    secure: new URL(appOrigin()).protocol === "https:",
    sameSite: "lax" as const,
    path: "/",
    maxAge,
  };
}

export function sameOrigin(request: Request) {
  try {
    return request.headers.get("origin") === appOrigin();
  } catch {
    return false;
  }
}

export async function organizationAccess(token: string, organizationId: string, switching = false) {
  const endpoint = new URL("/api/operator/organization-access", process.env.STATION_GRAPHQL_URL);
  endpoint.searchParams.set("organizationId", organizationId);
  const response = await fetch(endpoint, {
    method: switching ? "POST" : "GET",
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(3000),
  });

  if (response.status === 403) return null;
  if (!response.ok) throw new Error("Organization access check failed");
  const access = await response.json();
  if (access.organizationId !== organizationId || typeof access.role !== "string") {
    throw new Error("Invalid organization access response");
  }
  return { organizationId, role: access.role as string };
}

export async function verifiedSession(
  subject: string,
  token: string,
  refreshToken: string | undefined,
  expiresAt: number,
  selectedOrganization?: string,
): Promise<Session> {
  const { verify } = await getProvider();
  const { payload } = await verify(token, subject);
  const organization = payload.org_id ?? payload.tenant_id;
  if (typeof organization !== "string" || !organization.trim() || !payload.exp) {
    throw new Error("OIDC identity has no organization");
  }
  const access = await organizationAccess(token, selectedOrganization ?? organization);
  if (!access) throw new Error("OIDC identity has no active membership");
  return {
    expiresAt,
    tokenExpiresAt: payload.exp * 1000,
    token,
    refreshToken,
    user: {
      userId: subject,
      email: typeof payload.email === "string" ? payload.email : "",
      name: typeof payload.name === "string" ? payload.name : subject,
      roles: [access.role],
      activeOrganizationId: access.organizationId,
    },
  };
}

async function refresh(id: string, session: Session) {
  if (!session.refreshToken) throw new Error("OIDC session requires sign-in");
  const startedWith = session.token;
  const startedExpires = session.expiresAt;
  const { client } = await getProvider();
  const tokens = await oidc.refreshTokenGrant(client, session.refreshToken);
  // Logout may hold a detached record while waiting to revoke the rotated grant.
  session.refreshToken = tokens.refresh_token ?? session.refreshToken;
  const current = sessions.get(id);
  if (!current || current.token !== startedWith || current.expiresAt !== startedExpires) return;
  const updated = await verifiedSession(
    session.user.userId,
    tokens.access_token,
    session.refreshToken,
    session.expiresAt,
    session.user.activeOrganizationId,
  );
  const latest = sessions.get(id);
  if (!latest || latest.token !== startedWith || latest.expiresAt !== startedExpires) return;
  Object.assign(session, updated);
  sessions.save(id, session);
}

export function sessionRefreshInFlight(id: string) {
  return refreshLocks.has(id);
}

export function awaitSessionRefresh(id: string) {
  return refreshLocks.get(id)?.catch(() => undefined);
}

export async function resolveSession(id: string | undefined): Promise<AuthSession> {
  const session = id && sessions.get(id);
  if (id && session) {
    try {
      if (session.tokenExpiresAt <= Date.now() + 15_000) {
        let lock = refreshLocks.get(id);
        if (!lock) {
          lock = refresh(id, session).finally(() => {
            if (refreshLocks.get(id) === lock) refreshLocks.delete(id);
          });
          refreshLocks.set(id, lock);
        }
        await lock;
      }
      const current = sessions.get(id);
      if (current && current.expiresAt === session.expiresAt) {
        if (current.tokenExpiresAt > Date.now()) {
          return { user: current.user, token: current.token, isAuthenticated: true };
        }
        sessions.delete(id);
      }
    } catch {
      const current = sessions.get(id);
      if (current && current.token === session.token) sessions.delete(id);
    }
  }
  return { user: null, token: null, isAuthenticated: false };
}

export async function resolveActiveSession(id: string | undefined): Promise<AuthSession> {
  const anonymous = { user: null, token: null, isAuthenticated: false };
  const { user, token } = await resolveSession(id);
  if (!id || !user || !token) return anonymous;

  let access;
  try {
    access = await organizationAccess(token, user.activeOrganizationId);
  } catch {
    return anonymous;
  }
  const current = sessions.get(id);
  if (
    !current
    || current.token !== token
    || !sameAuthUser(current.user, user)
    || current.tokenExpiresAt <= Date.now()
  ) {
    return anonymous;
  }
  if (!access) {
    sessions.delete(id);
    return anonymous;
  }
  return { user: { ...user, roles: [access.role] }, token, isAuthenticated: true };
}

export const getSession = cache(async (): Promise<AuthSession> => {
  const { cookies } = await import("next/headers");
  return resolveActiveSession((await cookies()).get(SESSION_COOKIE_NAME)?.value);
});

export async function authorizeMutation(id: string | undefined, origin: string | null) {
  if (!id || origin !== appOrigin()) return null;
  const { token, user } = await resolveSession(id);
  if (!token || !user) return null;
  const organizationId = user.activeOrganizationId;
  try {
    if (!await organizationAccess(token, organizationId)) return null;
  } catch {
    return null;
  }
  const current = sessions.get(id);
  if (
    !current
    || current.token !== token
    || !sameAuthUser(current.user, user)
    || current.tokenExpiresAt <= Date.now()
  ) {
    return null;
  }
  return { Authorization: `Bearer ${token}`, "X-Tenant-Id": organizationId };
}

export async function getMutationAuthHeaders() {
  const { cookies, headers } = await import("next/headers");
  const [cookieStore, headerStore] = await Promise.all([cookies(), headers()]);
  return authorizeMutation(cookieStore.get(SESSION_COOKIE_NAME)?.value, headerStore.get("origin"));
}

export async function getAuthHeaders(): Promise<Record<string, string>> {
  const session = await getSession();
  if (!session.token || !session.user) return {};
  return {
    Authorization: `Bearer ${session.token}`,
    "X-Tenant-Id": session.user.activeOrganizationId,
  };
}
