import { NextRequest, NextResponse } from "next/server";
import {
  logoutBrowserSession,
  cookieOptions,
  isOidcConfigured,
  PRIVATE_HEADERS,
  sameOrigin,
  SESSION_COOKIE_NAME,
} from "@/lib/auth";
import { appOrigin } from "@/lib/oidc";

export async function POST(request: NextRequest) {
  if (!isOidcConfigured()) {
    return new NextResponse(null, { status: 503, headers: PRIVATE_HEADERS });
  }
  if (!sameOrigin(request)) {
    return new NextResponse(null, { status: 403, headers: PRIVATE_HEADERS });
  }

  const id = request.cookies.get(SESSION_COOKIE_NAME)?.value;
  try {
    if (id) await logoutBrowserSession(id);
  } catch {
    return new NextResponse(null, { status: 503, headers: PRIVATE_HEADERS });
  }

  const response = NextResponse.redirect(new URL("/sign-in", appOrigin()), {
    status: 303,
    headers: PRIVATE_HEADERS,
  });
  response.cookies.set(SESSION_COOKIE_NAME, "", cookieOptions(0));
  return response;
}
