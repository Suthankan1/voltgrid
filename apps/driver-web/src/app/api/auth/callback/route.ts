import { NextRequest, NextResponse } from "next/server";
import {
  cookieOptions,
  isOidcConfigured,
  LOGIN_COOKIE_NAME,
  logins,
  PRIVATE_HEADERS,
  SESSION_COOKIE_NAME,
  SESSION_MAX_AGE,
  sessions,
  verifiedSession,
} from "@/lib/auth";
import { driverReturnPath } from "@/lib/driver-auth-chrome";
import { appOrigin, getProvider, oidc } from "@/lib/oidc";

export async function GET(request: NextRequest) {
  if (!isOidcConfigured()) {
    return NextResponse.json(
      { error: "Sign-in failed" },
      { status: 401, headers: PRIVATE_HEADERS },
    );
  }

  const id = request.cookies.get(LOGIN_COOKIE_NAME)?.value;
  const login = id && logins.get(id);
  if (id) logins.delete(id);

  try {
    if (!login || !login.verifier || !login.state || !login.nonce) {
      throw new Error("Invalid login transaction");
    }
    const callback = new URL("/api/auth/callback", appOrigin());
    callback.search = request.nextUrl.search;
    const names = new Set<string>();
    for (const name of callback.searchParams.keys()) {
      if (names.has(name)) throw new Error("Ambiguous callback parameters");
      names.add(name);
    }
    const { client } = await getProvider();
    const tokens = await oidc.authorizationCodeGrant(client, callback, {
      pkceCodeVerifier: login.verifier,
      expectedState: login.state,
      expectedNonce: login.nonce,
      idTokenExpected: true,
    });
    const identity = tokens.claims();
    if (!identity?.sub) throw new Error("Missing OIDC subject");
    const session = await verifiedSession(
      identity.sub,
      tokens.access_token,
      tokens.refresh_token,
      Date.now() + SESSION_MAX_AGE * 1000,
    );
    const prior = request.cookies.get(SESSION_COOKIE_NAME)?.value;
    if (prior) sessions.delete(prior);
    const sessionId = sessions.create(session);
    const response = NextResponse.redirect(new URL(driverReturnPath(login.returnPath), appOrigin()), {
      headers: PRIVATE_HEADERS,
    });
    response.cookies.set(LOGIN_COOKIE_NAME, "", cookieOptions(0));
    response.cookies.set(SESSION_COOKIE_NAME, sessionId, cookieOptions(SESSION_MAX_AGE));
    return response;
  } catch {
    const response = NextResponse.json(
      { error: "Sign-in failed" },
      { status: 401, headers: PRIVATE_HEADERS },
    );
    if (id) response.cookies.delete(LOGIN_COOKIE_NAME);
    return response;
  }
}
